package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.Album
import com.example.model.Artist
import com.example.model.PlayerUiState
import com.example.model.Song
import com.example.model.UserProfile
import com.example.ui.components.AlbumCard
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.SongRowItem
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite

@Composable
fun ArtistDetailScreen(
    artistId: String,
    artist: Artist?,
    songs: List<Song>,
    detailSongs: List<Song>,
    detailLoading: Boolean,
    allAlbums: List<Album>,
    profile: UserProfile,
    playerState: PlayerUiState,
    onLoadArtistSongs: (String, String) -> Unit,
    onBack: () -> Unit,
    onToggleFollow: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onReportSong: (Song) -> Unit
) {
    BackHandler(onBack = onBack)

    val fallbackSong = remember(artistId, songs) {
        songs.firstOrNull { it.artistId == artistId }
    }
    val artistName = artist?.name ?: fallbackSong?.artistName ?: "Artist"

    LaunchedEffect(artistId, artistName) {
        onLoadArtistSongs(artistId, artistName)
    }

    val artistSongs = remember(artistId, artistName, songs, detailSongs) {
        if (detailSongs.isNotEmpty()) detailSongs
        else songs.filter { it.artistId == artistId || it.artistName.equals(artistName, ignoreCase = true) }
    }
    val artistAlbums = remember(artistId, artistName, allAlbums) {
        allAlbums.filter { it.artistId == artistId || it.artistName.equals(artistName, ignoreCase = true) }
    }
    val isFollowing = artistId in profile.followedArtistIds
    val headerImage = artist?.photoUrl?.ifBlank { null }
        ?: artistSongs.firstOrNull()?.coverUrl
        ?: fallbackSong?.coverUrl
        ?: ""

    LazyColumn(
        contentPadding = PaddingValues(bottom = 190.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                BlueGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    buttonSize = 48.dp,
                    iconSize = 22.dp,
                    tint = TextWhite
                )
                Text(
                    text = artistName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        }

        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = headerImage,
                        contentDescription = artistName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(2.dp, PrimaryBlue, CircleShape)
                    )
                    Text(
                        text = artistName,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Text(
                        text = "${artist?.genres?.firstOrNull() ?: artist?.primaryLanguage ?: fallbackSong?.language ?: "Music"} • ${artist?.monthlyListeners ?: "Live Saavn"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArtistLightBlue
                    )
                    if (!artist?.bio.isNullOrBlank()) {
                        Text(
                            text = artist?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = ArtistLightBlue
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GradientPillButton(
                            onClick = { artistSongs.firstOrNull()?.let { onPlaySong(it, artistSongs) } },
                            enabled = artistSongs.isNotEmpty(),
                            height = 48.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play Top Tracks", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        }
                        GlassPillButton(
                            onClick = { onToggleFollow(artistId) },
                            height = 48.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("follow_artist_button")
                        ) {
                            Text(
                                text = if (isFollowing) "Following" else "Follow",
                                color = if (isFollowing) NeonGreen else TextWhite,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Top Tracks (${artistSongs.size})",
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (detailLoading && artistSongs.isEmpty()) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            }
        } else {
            items(artistSongs, key = { "artist_song_${it.id}" }) { song ->
                SongRowItem(
                    song = song,
                    isCurrent = playerState.currentSong?.id == song.id,
                    isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                    isLiked = song.id in profile.likedSongIds,
                    isDownloaded = song.id in profile.downloadedSongIds,
                    onPlayClick = { onPlaySong(song, artistSongs) },
                    onLikeClick = { onToggleLike(song.id) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onDownloadClick = { onDownloadSong(song) },
                    onArtistClick = {},
                    onReportClick = { onReportSong(song) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (artistAlbums.isNotEmpty()) {
            item {
                SectionHeader(title = "Albums", modifier = Modifier.padding(horizontal = 16.dp))
            }
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artistAlbums, key = { it.id }) { album ->
                        AlbumCard(album = album, onClick = { onOpenAlbum(album.id) })
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumDetailScreen(
    albumId: String,
    album: Album?,
    songs: List<Song>,
    detailSongs: List<Song>,
    detailLoading: Boolean,
    profile: UserProfile,
    playerState: PlayerUiState,
    onLoadAlbumSongs: (Album) -> Unit,
    onBack: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit
) {
    BackHandler(onBack = onBack)

    LaunchedEffect(albumId, album) {
        if (album != null) {
            onLoadAlbumSongs(album)
        }
    }

    val albumSongs = remember(albumId, songs, detailSongs) {
        if (detailSongs.isNotEmpty()) detailSongs
        else songs.filter { it.albumId == albumId }
    }
    val albumTitle = album?.title ?: albumSongs.firstOrNull()?.albumName ?: "Album"
    val albumArtist = album?.artistName ?: albumSongs.firstOrNull()?.artistName ?: "Artist"
    val albumCover = album?.coverUrl?.ifBlank { null } ?: albumSongs.firstOrNull()?.coverUrl ?: ""
    val albumYear = album?.releaseYear ?: 2024
    val albumLanguage = album?.language ?: albumSongs.firstOrNull()?.language ?: ""

    LazyColumn(
        contentPadding = PaddingValues(bottom = 190.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                BlueGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    buttonSize = 48.dp,
                    iconSize = 22.dp,
                    tint = TextWhite
                )
                Text(
                    text = "Album",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        }

        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AsyncImage(
                        model = albumCover,
                        contentDescription = albumTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(112.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, PrimaryBlue, RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = albumTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Text(
                            text = albumArtist,
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonGreen
                        )
                        Text(
                            text = "$albumYear • $albumLanguage",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArtistLightBlue
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GradientPillButton(
                            onClick = { albumSongs.firstOrNull()?.let { onPlaySong(it, albumSongs) } },
                            enabled = albumSongs.isNotEmpty(),
                            height = 48.dp
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play Album", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (detailLoading && albumSongs.isEmpty()) {
            item {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    CircularProgressIndicator(color = NeonGreen)
                }
            }
        } else {
            items(albumSongs, key = { "album_song_${it.id}" }) { song ->
                SongRowItem(
                    song = song,
                    isCurrent = playerState.currentSong?.id == song.id,
                    isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                    isLiked = song.id in profile.likedSongIds,
                    isDownloaded = song.id in profile.downloadedSongIds,
                    onPlayClick = { onPlaySong(song, albumSongs) },
                    onLikeClick = { onToggleLike(song.id) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onDownloadClick = { onDownloadSong(song) },
                    onArtistClick = { onOpenArtist(song.artistId) },
                    onReportClick = { onReportSong(song) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
