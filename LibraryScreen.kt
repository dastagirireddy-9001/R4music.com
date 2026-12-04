package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Artist
import com.example.model.PlayerUiState
import com.example.model.Playlist
import com.example.model.Song
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.ArtistAvatar
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.SongRowItem
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassSurfaceSolid
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite

@Composable
fun LibraryScreen(
    songs: List<Song>,
    topArtists: List<Artist>,
    profile: UserProfile,
    playlistsState: UiState<List<Playlist>>,
    playerState: PlayerUiState,
    initialTab: Int = 0,
    onCreatePlaylist: (String, String) -> Unit,
    onUpdatePlaylist: (Playlist, String, String, List<String>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var selectedPlaylistId by remember { mutableStateOf<String?>(null) }

    val playlists = (playlistsState as? UiState.Success)?.data ?: emptyList()
    val likedSongs = remember(songs, profile.likedSongIds) {
        profile.likedSongIds.mapNotNull { id -> songs.find { it.id == id } }
    }
    val downloadedSongs = remember(songs, profile.downloadedSongIds) {
        profile.downloadedSongIds.mapNotNull { id -> songs.find { it.id == id } }
    }
    val followedArtists = remember(topArtists, profile.followedArtistIds) {
        topArtists.filter { it.id in profile.followedArtistIds }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = GlassFill,
        labelColor = ArtistLightBlue,
        selectedContainerColor = BlueGlassFill,
        selectedLabelColor = NeonGreen
    )

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = if (selectedTab == 1) "Liked Songs" else "Your Library",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
                GradientPillButton(
                    onClick = { showCreateDialog = true },
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("new_playlist_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = TextOnNeon, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Playlist", color = TextOnNeon, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                val tabs = listOf("Playlists", "Liked (${likedSongs.size})", "Downloads", "Artists")
                tabs.forEachIndexed { index, title ->
                    FilterChip(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            selectedPlaylistId = null
                        },
                        colors = chipColors,
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedTab == index,
                            borderColor = GlassBorder,
                            selectedBorderColor = NeonGreen
                        ),
                        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("library_tab_$index")
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val openedPlaylist = playlists.find { it.id == selectedPlaylistId }
                if (openedPlaylist != null) {
                    val plSongs = openedPlaylist.songIds.mapNotNull { id -> songs.find { it.id == id } }
                    item {
                        GlassCard(
                            cornerRadius = 20.dp,
                            isActive = true,
                            contentPadding = PaddingValues(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        openedPlaylist.title,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = TextWhite
                                    )
                                    TextButton(onClick = { selectedPlaylistId = null }) {
                                        Text("All Playlists", color = NeonGreen)
                                    }
                                }
                                if (openedPlaylist.description.isNotBlank()) {
                                    Text(
                                        openedPlaylist.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ArtistLightBlue
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GradientPillButton(
                                        onClick = { plSongs.firstOrNull()?.let { onPlaySong(it, plSongs) } },
                                        enabled = plSongs.isNotEmpty(),
                                        height = 48.dp
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Play All", color = TextOnNeon, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = { editingPlaylist = openedPlaylist },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit playlist", tint = PrimaryBlue)
                                    }
                                    IconButton(
                                        onClick = {
                                            onDeletePlaylist(openedPlaylist.id)
                                            selectedPlaylistId = null
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete playlist", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }

                    if (plSongs.isEmpty()) {
                        item {
                            Text(
                                text = "This playlist is empty. Tap the 3-dot menu on any track to add songs.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ArtistLightBlue,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    } else {
                        items(plSongs, key = { "pl_${openedPlaylist.id}_${it.id}" }) { song ->
                            SongRowItem(
                                song = song,
                                isCurrent = playerState.currentSong?.id == song.id,
                                isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                                isLiked = song.id in profile.likedSongIds,
                                isDownloaded = song.id in profile.downloadedSongIds,
                                onPlayClick = { onPlaySong(song, plSongs) },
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
                } else {
                    if (playlists.isEmpty()) {
                        item {
                            GlassCard(
                                cornerRadius = 20.dp,
                                contentPadding = PaddingValues(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "No playlists yet",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextWhite
                                    )
                                    Text(
                                        "Create a custom playlist or save an AI Mood Playlist.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ArtistLightBlue
                                    )
                                }
                            }
                        }
                    } else {
                        items(playlists, key = { it.id }) { pl ->
                            GlassCard(
                                cornerRadius = 20.dp,
                                onClick = { selectedPlaylistId = pl.id },
                                contentPadding = PaddingValues(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("playlist_item_${pl.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            pl.title,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextWhite
                                        )
                                        Text(
                                            text = "${pl.songIds.size} songs" +
                                                if (pl.description.isNotBlank()) " • ${pl.description}" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ArtistLightBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingPlaylist = pl },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Rename ${pl.title}", tint = PrimaryBlue)
                                    }
                                    IconButton(
                                        onClick = { onDeletePlaylist(pl.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete ${pl.title}", tint = ErrorRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    GlassCard(
                        cornerRadius = 20.dp,
                        isActive = true,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GreenGlassFill)
                                        .border(1.2.dp, GreenGlassBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = NeonGreen)
                                }
                                Column {
                                    Text(
                                        "Liked Songs",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextWhite
                                    )
                                    Text(
                                        "${likedSongs.size} saved favorites",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ArtistLightBlue
                                    )
                                }
                            }
                            if (likedSongs.isNotEmpty()) {
                                GradientPillButton(
                                    onClick = { onPlaySong(likedSongs.first(), likedSongs) },
                                    height = 48.dp,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Play", color = TextOnNeon, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (likedSongs.isEmpty()) {
                    item {
                        Text(
                            "Tap the heart icon on any song to save it to Liked Songs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(likedSongs, key = { "liked_${it.id}" }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrent = playerState.currentSong?.id == song.id,
                            isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                            isLiked = true,
                            isDownloaded = song.id in profile.downloadedSongIds,
                            onPlayClick = { onPlaySong(song, likedSongs) },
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

            2 -> {
                if (downloadedSongs.isEmpty()) {
                    item {
                        GlassCard(
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.DownloadDone, null, tint = NeonGreen)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "No downloaded songs yet. Use the download button in the player or track menu.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArtistLightBlue
                                )
                            }
                        }
                    }
                } else {
                    items(downloadedSongs, key = { "dl_${it.id}" }) { song ->
                        SongRowItem(
                            song = song,
                            isCurrent = playerState.currentSong?.id == song.id,
                            isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                            isLiked = song.id in profile.likedSongIds,
                            isDownloaded = true,
                            onPlayClick = { onPlaySong(song, downloadedSongs) },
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

            else -> {
                if (followedArtists.isEmpty()) {
                    item {
                        Text(
                            "Follow artists to keep track of their latest releases here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            followedArtists.chunked(3).forEach { rowArtists ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowArtists.forEach { artist ->
                                        ArtistAvatar(
                                            artist = artist,
                                            onClick = { onOpenArtist(artist.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "library_r4_footer") {
            R4MusicFooter(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "Create Playlist",
            initialName = "",
            initialDescription = "",
            onDismiss = { showCreateDialog = false },
            onSave = { name, desc ->
                onCreatePlaylist(name, desc)
                showCreateDialog = false
            }
        )
    }

    editingPlaylist?.let { pl ->
        PlaylistEditorDialog(
            title = "Edit Playlist",
            initialName = pl.title,
            initialDescription = pl.description,
            onDismiss = { editingPlaylist = null },
            onSave = { name, desc ->
                onUpdatePlaylist(pl, name, desc, pl.songIds)
                editingPlaylist = null
            }
        )
    }
}

@Composable
private fun PlaylistEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = GlassBorder,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = ArtistLightBlue,
        cursorColor = NeonGreen
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassSurfaceSolid,
        titleContentColor = TextWhite,
        textContentColor = TextWhite,
        title = { Text(title, color = TextWhite, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onSave(name.trim(), description.trim()) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = TextOnNeon
                ),
                modifier = Modifier.testTag("save_playlist_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PrimaryBlue) }
        }
    )
}
