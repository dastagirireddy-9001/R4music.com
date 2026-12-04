package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.firebase.AiDjResult
import com.example.firebase.AiPlaylistResult
import com.example.model.PlayerUiState
import com.example.model.Song
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.SongRowItem
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStudioScreen(
    songs: List<Song>,
    profile: UserProfile,
    playerState: PlayerUiState,
    aiDjState: UiState<AiDjResult?>,
    moodPlaylistState: UiState<AiPlaylistResult?>,
    onRunAiDj: (String) -> Unit,
    onGenerateMoodPlaylist: (String) -> Unit,
    onSaveAiPlaylist: (AiPlaylistResult) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit,
    modifier: Modifier = Modifier
) {
    var djPrompt by remember { mutableStateOf("Energetic Telugu & Hindi tracks for a late-night drive") }
    var moodPrompt by remember { mutableStateOf("Rainy day calm focus") }

    val quickMoods = listOf(
        "Happy",
        "Sad",
        "Chill",
        "Workout",
        "Late Night Drive",
        "Telugu Party",
        "Romantic",
        "Focus Study"
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = GlassBorder,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = ArtistLightBlue,
        cursorColor = NeonGreen,
        focusedContainerColor = GlassFillSubtle,
        unfocusedContainerColor = GlassFillSubtle
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 190.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Glass AI Studio Header Card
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
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ai_dj_hero_1796314481116),
                        contentDescription = "R4music AI DJ Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.2.dp, PrimaryBlue.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "R4music AI Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Smart DJ mixes & instant mood playlists",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArtistLightBlue
                        )
                    }
                }
            }
        }

        // AI DJ Glass Card
        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = NeonGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "AI DJ Mix",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }
                    Text(
                        text = "Describe your vibe and R4music will pick a tailored mix and start playing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArtistLightBlue
                    )
                    OutlinedTextField(
                        value = djPrompt,
                        onValueChange = { djPrompt = it },
                        label = { Text("Tell R4music AI DJ what you want") },
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_dj_prompt_input")
                    )
                    GradientPillButton(
                        onClick = { onRunAiDj(djPrompt) },
                        enabled = aiDjState !is UiState.Loading && songs.isNotEmpty(),
                        height = 50.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_ai_dj_button")
                    ) {
                        if (aiDjState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TextOnNeon
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Curating your DJ mix...", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Launch AI DJ Mix", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        }
                    }

                    when (aiDjState) {
                        is UiState.Error -> {
                            Text(aiDjState.message, color = ErrorRed)
                        }
                        is UiState.Success -> {
                            val mix = aiDjState.data
                            if (mix != null) {
                                val mixSongs = mix.songIds.mapNotNull { id -> songs.find { it.id == id } }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    mix.moodTag.ifBlank { "AI DJ Mix" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonGreen
                                )
                                Text(
                                    mix.djScript,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArtistLightBlue
                                )
                                mixSongs.forEach { song ->
                                    SongRowItem(
                                        song = song,
                                        isCurrent = playerState.currentSong?.id == song.id,
                                        isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                                        isLiked = song.id in profile.likedSongIds,
                                        isDownloaded = song.id in profile.downloadedSongIds,
                                        onPlayClick = { onPlaySong(song, mixSongs) },
                                        onLikeClick = { onToggleLike(song.id) },
                                        onAddToQueue = { onAddToQueue(song) },
                                        onAddToPlaylist = { onAddToPlaylist(song) },
                                        onDownloadClick = { onDownloadSong(song) },
                                        onArtistClick = { onOpenArtist(song.artistId) },
                                        onReportClick = { onReportSong(song) }
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Mood Playlist Generator Glass Card
        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "AI Mood Playlist Generator",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickMoods.forEach { mood ->
                            AssistChip(
                                onClick = {
                                    moodPrompt = mood
                                    onGenerateMoodPlaylist(mood)
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = GlassFill,
                                    labelColor = TextWhite
                                ),
                                border = AssistChipDefaults.assistChipBorder(
                                    enabled = true,
                                    borderColor = GlassBorder
                                ),
                                label = { Text(mood) },
                                modifier = Modifier.testTag("mood_chip_${mood.lowercase().replace(" ", "_")}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = moodPrompt,
                        onValueChange = { moodPrompt = it },
                        label = { Text("Or type any custom mood") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    GradientPillButton(
                        onClick = { onGenerateMoodPlaylist(moodPrompt) },
                        enabled = moodPlaylistState !is UiState.Loading && songs.isNotEmpty(),
                        height = 50.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_mood_playlist_button")
                    ) {
                        if (moodPlaylistState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = TextOnNeon
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Building playlist...", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        } else {
                            Text("Generate Mood Playlist", color = TextOnNeon, fontWeight = FontWeight.Bold)
                        }
                    }

                    when (moodPlaylistState) {
                        is UiState.Error -> {
                            Text(moodPlaylistState.message, color = ErrorRed)
                        }
                        is UiState.Success -> {
                            val generated = moodPlaylistState.data
                            if (generated != null) {
                                val genSongs = generated.songIds.mapNotNull { id -> songs.find { it.id == id } }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    generated.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonGreen
                                )
                                Text(
                                    generated.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArtistLightBlue
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GradientPillButton(
                                        onClick = { genSongs.firstOrNull()?.let { onPlaySong(it, genSongs) } },
                                        enabled = genSongs.isNotEmpty(),
                                        height = 48.dp
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null, tint = TextOnNeon)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Play", color = TextOnNeon, fontWeight = FontWeight.Bold)
                                    }
                                    GlassPillButton(
                                        onClick = { onSaveAiPlaylist(generated) },
                                        height = 48.dp,
                                        modifier = Modifier.testTag("save_ai_playlist_button")
                                    ) {
                                        Icon(Icons.Filled.BookmarkAdd, null, tint = PrimaryBlue)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Save", color = TextWhite, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                genSongs.forEach { song ->
                                    SongRowItem(
                                        song = song,
                                        isCurrent = playerState.currentSong?.id == song.id,
                                        isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                                        isLiked = song.id in profile.likedSongIds,
                                        isDownloaded = song.id in profile.downloadedSongIds,
                                        onPlayClick = { onPlaySong(song, genSongs) },
                                        onLikeClick = { onToggleLike(song.id) },
                                        onAddToQueue = { onAddToQueue(song) },
                                        onAddToPlaylist = { onAddToPlaylist(song) },
                                        onDownloadClick = { onDownloadSong(song) },
                                        onArtistClick = { onOpenArtist(song.artistId) },
                                        onReportClick = { onReportSong(song) }
                                    )
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }

        item(key = "ai_studio_r4_footer") {
            R4MusicFooter(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
}
