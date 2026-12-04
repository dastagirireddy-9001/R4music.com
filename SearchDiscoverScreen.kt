package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.firebase.AiSearchResult
import com.example.model.PlayerUiState
import com.example.model.Song
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.GlassSongRowSkeleton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4CoverImage
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration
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
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SearchDiscoverScreen(
    songs: List<Song>,
    liveSearchSongs: List<Song>,
    liveSearchLoading: Boolean,
    liveSearchError: String?,
    recentSearches: List<String>,
    profile: UserProfile,
    playerState: PlayerUiState,
    aiSearchState: UiState<AiSearchResult?>,
    listState: LazyListState = rememberLazyListState(),
    onLiveSearch: (String) -> Unit,
    onRecordRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onRunAiSearch: (String) -> Unit,
    onClearAiSearch: () -> Unit,
    onOpenAiDj: () -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit,
    onOpenAdminHidden: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("All") }
    var selectedGenre by remember { mutableStateOf("All") }
    var selectedMood by remember { mutableStateOf("All") }
    var visibleResultCount by remember { mutableIntStateOf(20) }

    // Instant live Saavn search + hidden /admin trigger
    LaunchedEffect(query) {
        val trimmed = query.trim()
        if (trimmed.equals("/admin", ignoreCase = true)) {
            query = ""
            onLiveSearch("")
            onOpenAdminHidden()
            return@LaunchedEffect
        }
        visibleResultCount = 20
        if (trimmed.isEmpty()) {
            onLiveSearch("")
        } else {
            delay(180L)
            onLiveSearch(trimmed)
        }
    }

    val activeSource = if (query.isNotBlank()) liveSearchSongs else songs

    val languages = remember(activeSource) {
        (listOf("All", "Telugu", "Hindi", "English", "Tamil") + activeSource.map { it.language })
            .filter { it.isNotBlank() }
            .distinct()
    }
    val genres = remember(activeSource) {
        listOf("All") + activeSource.map { it.genre }.filter { it.isNotBlank() }.distinct()
    }
    val moods = remember(activeSource) {
        listOf("All") + activeSource.map { it.mood }.filter { it.isNotBlank() }.distinct()
    }

    val filteredSongs = remember(activeSource, selectedLanguage, selectedGenre, selectedMood) {
        activeSource.filter { song ->
            val matchesLang = selectedLanguage == "All" || song.language.equals(selectedLanguage, true)
            val matchesGenre = selectedGenre == "All" || song.genre.equals(selectedGenre, true)
            val matchesMood = selectedMood == "All" || song.mood.equals(selectedMood, true)
            matchesLang && matchesGenre && matchesMood
        }
    }

    val visibleSongs = remember(filteredSongs, visibleResultCount) {
        filteredSongs.take(visibleResultCount)
    }

    LaunchedEffect(listState, filteredSongs.size, visibleResultCount) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastIndex ->
                val totalItems = listState.layoutInfo.totalItemsCount
                if (lastIndex != null &&
                    totalItems > 0 &&
                    lastIndex >= totalItems - 6 &&
                    visibleResultCount < filteredSongs.size
                ) {
                    visibleResultCount = (visibleResultCount + 20).coerceAtMost(filteredSongs.size)
                }
            }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 12.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        item(key = "search_header") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Search & Discover",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(BlueGlassFill)
                                .border(1.dp, BlueGlassBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenAiDj)
                                .testTag("search_ai_dj_shortcut")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Open R4music AI Studio",
                                tint = NeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassFill)
                                .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                .clickable {
                                    if (query.isNotBlank()) onLiveSearch(query) else onRefreshCatalog()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh search results",
                                tint = PrimaryBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Frosted Glass Search Input with Primary Blue icon
                val searchHighlighted = isSearchFocused || query.isNotBlank()
                val searchShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(searchShape)
                        .background(GlassFill)
                        .border(
                            width = if (searchHighlighted) 1.5.dp else 1.dp,
                            color = if (searchHighlighted) PrimaryBlue else GlassBorder,
                            shape = searchShape
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = PrimaryBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search songs, artists...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ArtistLightBlue
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = {
                                    query = it
                                    if (it.isBlank()) onClearAiSearch()
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextWhite),
                                cursorBrush = SolidColor(NeonGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isSearchFocused = it.isFocused }
                                    .testTag("search_input_field")
                            )
                        }
                        if (query.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    query = ""
                                    onClearAiSearch()
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear search",
                                    tint = ArtistLightBlue
                                )
                            }
                        }
                    }
                }

                // Live Glass Dropdown Results
                if (query.isNotBlank()) {
                    GlassCard(
                        cornerRadius = 20.dp,
                        isActive = true,
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_search_glass_dropdown")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (liveSearchLoading) "Searching \"$query\"..." else "Results (${liveSearchSongs.size})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = NeonGreen
                                )
                                if (liveSearchSongs.isNotEmpty()) {
                                    Text(
                                        text = "Tap to play",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArtistLightBlue
                                    )
                                }
                            }

                            if (liveSearchLoading) {
                                GlassSongRowSkeleton()
                                GlassSongRowSkeleton()
                                GlassSongRowSkeleton()
                            } else if (liveSearchSongs.isEmpty()) {
                                Text(
                                    text = "No matches for \"$query\" yet. Try another artist or song title.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArtistLightBlue,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                liveSearchSongs.take(5).forEach { song ->
                                    val isCurrent = playerState.currentSong?.id == song.id
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (isCurrent) GreenGlassFill else GlassFill)
                                            .border(
                                                width = 1.dp,
                                                color = if (isCurrent) NeonGreen else GlassBorder,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                onRecordRecentSearch(query)
                                                onPlaySong(song, liveSearchSongs)
                                            }
                                            .padding(8.dp)
                                            .testTag("dropdown_song_${song.id}")
                                    ) {
                                        R4CoverImage(
                                            url = song.coverUrl,
                                            contentDescription = song.title,
                                            sizePx = 200,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = song.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isCurrent) NeonGreen else TextWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${song.artistName} • ${formatDuration(song.durationSec)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ArtistLightBlue,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(GreenGlassFill)
                                                .border(1.2.dp, GreenGlassBorder, CircleShape)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play ${song.title}",
                                                tint = NeonGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Searches Glass Chips
                if (recentSearches.isNotEmpty()) {
                    val recentRowState = rememberLazyListState()
                    val recentSnap = rememberSnapFlingBehavior(lazyListState = recentRowState)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Recent Searches",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArtistLightBlue
                            )
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = PrimaryBlue,
                                modifier = Modifier
                                    .clickable(onClick = onClearRecentSearches)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        LazyRow(
                            state = recentRowState,
                            flingBehavior = recentSnap,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("recent_searches_row")
                        ) {
                            items(recentSearches, key = { "recent_q_$it" }) { recent ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(GlassFill)
                                        .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                                        .clickable {
                                            query = recent
                                            onRecordRecentSearch(recent)
                                        }
                                        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                                        .testTag("recent_search_chip_$recent")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.History,
                                        contentDescription = null,
                                        tint = PrimaryBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = recent,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextWhite
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .clickable { onRemoveRecentSearch(recent) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Remove $recent",
                                            tint = ArtistLightBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Intent Search Blue->Green Gradient CTA + Reset Filters
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientPillButton(
                        onClick = {
                            val effective = query.ifBlank { "calm Telugu songs for studying" }
                            onRecordRecentSearch(effective)
                            onRunAiSearch(effective)
                        },
                        height = 48.dp,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("ai_search_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, null, tint = TextOnNeon, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "AI Intent Search",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextOnNeon
                        )
                    }
                    if (selectedLanguage != "All" || selectedGenre != "All" || selectedMood != "All") {
                        TextButton(onClick = {
                            selectedLanguage = "All"
                            selectedGenre = "All"
                            selectedMood = "All"
                        }) {
                            Text("Reset Filters", color = NeonGreen)
                        }
                    }
                }
            }
        }

        // AI Search Result Card
        item(key = "ai_search_results") {
            when (aiSearchState) {
                is UiState.Loading -> {
                    GlassCard(
                        cornerRadius = 20.dp,
                        isActive = true,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = NeonGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Finding your vibe on R4music...", color = TextWhite)
                        }
                    }
                }
                is UiState.Error -> {
                    GlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(text = aiSearchState.message, color = ErrorRed)
                    }
                }
                is UiState.Success -> {
                    val aiRes = aiSearchState.data
                    if (aiRes != null) {
                        val combinedPool = (liveSearchSongs + songs).distinctBy { it.id }
                        val aiSongs = aiRes.songIds.mapNotNull { id -> combinedPool.find { it.id == id } }
                        GlassCard(
                            cornerRadius = 20.dp,
                            isActive = true,
                            contentPadding = PaddingValues(14.dp),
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
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.AutoAwesome, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            "AI Matches (${aiSongs.size})",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = TextWhite
                                        )
                                    }
                                    TextButton(onClick = onClearAiSearch) {
                                        Text("Dismiss", color = PrimaryBlue)
                                    }
                                }
                                Text(
                                    text = aiRes.intentSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ArtistLightBlue
                                )
                                aiSongs.forEach { song ->
                                    SongRowItem(
                                        song = song,
                                        isCurrent = playerState.currentSong?.id == song.id,
                                        isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                                        isLiked = song.id in profile.likedSongIds,
                                        isDownloaded = song.id in profile.downloadedSongIds,
                                        onPlayClick = { onPlaySong(song, aiSongs) },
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
                    }
                }
            }
        }

        // Quick Explore Glass Tiles
        item(key = "quick_explore_tiles") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                GlassSectionHeader(
                    title = "Explore Vibes",
                    actionLabel = null,
                    onActionClick = null
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassExploreTile(
                        title = "Telugu Hits",
                        accent = NeonGreen,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            query = "telugu super hits"
                            onRecordRecentSearch("telugu super hits")
                        }
                    )
                    GlassExploreTile(
                        title = "Hindi Hits",
                        accent = PrimaryBlue,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            query = "hindi hits"
                            onRecordRecentSearch("hindi hits")
                        }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GlassExploreTile(
                        title = "Tamil Beats",
                        accent = PrimaryBlue,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            query = "tamil hits"
                            onRecordRecentSearch("tamil hits")
                        }
                    )
                    GlassExploreTile(
                        title = "Melody & Chill",
                        accent = NeonGreen,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            query = "telugu melody hits"
                            onRecordRecentSearch("telugu melody hits")
                        }
                    )
                }
            }
        }

        item(key = "filter_language") {
            GlassFilterRow(
                label = "Language",
                options = languages,
                selected = selectedLanguage,
                onSelect = { selectedLanguage = it }
            )
        }

        item(key = "filter_mood") {
            GlassFilterRow(
                label = "Mood",
                options = moods,
                selected = selectedMood,
                onSelect = { selectedMood = it }
            )
        }

        item(key = "filter_genre") {
            GlassFilterRow(
                label = "Genre",
                options = genres,
                selected = selectedGenre,
                onSelect = { selectedGenre = it }
            )
        }

        item(key = "results_header") {
            val headerTitle = if (query.isNotBlank()) {
                "Results for \"$query\" (${filteredSongs.size})"
            } else {
                "Popular Tracks (${filteredSongs.size})"
            }
            GlassSectionHeader(
                title = headerTitle,
                actionLabel = null,
                onActionClick = null,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        if (liveSearchLoading) {
            items(5) {
                GlassSongRowSkeleton(modifier = Modifier.padding(horizontal = 14.dp))
            }
        } else if (visibleSongs.isEmpty()) {
            item(key = "empty_search_state") {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = if (query.isNotBlank()) "No tracks matched \"$query\". Try another song or artist." else "Start typing above to search songs and artists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ArtistLightBlue
                    )
                }
            }
        } else {
            itemsIndexed(visibleSongs, key = { _, song -> "search_${song.id}" }) { _, song ->
                SongRowItem(
                    song = song,
                    isCurrent = playerState.currentSong?.id == song.id,
                    isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                    isLiked = song.id in profile.likedSongIds,
                    isDownloaded = song.id in profile.downloadedSongIds,
                    onPlayClick = {
                        if (query.isNotBlank()) onRecordRecentSearch(query)
                        onPlaySong(song, filteredSongs)
                    },
                    onLikeClick = { onToggleLike(song.id) },
                    onAddToQueue = { onAddToQueue(song) },
                    onAddToPlaylist = { onAddToPlaylist(song) },
                    onDownloadClick = { onDownloadSong(song) },
                    onArtistClick = { onOpenArtist(song.artistId) },
                    onReportClick = { onReportSong(song) },
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }
        }

        item(key = "search_r4_footer") {
            R4MusicFooter(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun GlassFilterRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val rowState = rememberLazyListState()
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = GlassFill,
        labelColor = ArtistLightBlue,
        selectedContainerColor = BlueGlassFill,
        selectedLabelColor = NeonGreen
    )
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ArtistLightBlue,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(options) { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected == option,
                        borderColor = GlassBorder,
                        selectedBorderColor = NeonGreen
                    ),
                    label = { Text(option, fontWeight = if (selected == option) FontWeight.Bold else FontWeight.Medium) }
                )
            }
        }
    }
}

@Composable
private fun GlassExploreTile(
    title: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 20.dp,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier.height(68.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextWhite
            )
        }
    }
}
