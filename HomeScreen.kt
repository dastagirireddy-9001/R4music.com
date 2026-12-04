package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AmazonPlaylistsCatalog
import com.example.model.MegaPlaylistSpec
import com.example.model.MegaPlaylistState
import com.example.model.MegaPlaylistsCatalog
import com.example.model.PlayerUiState
import com.example.model.ResumePlaybackState
import com.example.model.Song
import com.example.model.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPlaylistCardSkeleton
import com.example.ui.components.GlassSectionHeader
import com.example.ui.components.GlassSongRowSkeleton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.LimeEqualizerBars
import com.example.ui.components.NeonGradientProgressBar
import com.example.ui.components.R4CoverImage
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.R4MusicLogo
import com.example.ui.components.SongRowItem
import com.example.ui.components.formatDuration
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
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    megaPlaylists: Map<String, MegaPlaylistState>,
    allSongs: List<Song>,
    resumeState: ResumePlaybackState?,
    playerState: PlayerUiState,
    catalogLoading: Boolean,
    profile: UserProfile,
    loggedInUserName: String,
    broadcastMessage: String,
    listState: LazyListState = rememberLazyListState(),
    onResumeSavedPlayback: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenLiked: () -> Unit,
    onOpenMegaPlaylist: (String) -> Unit,
    onPlayMegaPlaylist: (String) -> Unit,
    onPlaySong: (Song, List<Song>) -> Unit,
    onToggleLike: (String) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onDownloadSong: (Song) -> Unit,
    onOpenArtist: (String) -> Unit,
    onReportSong: (Song) -> Unit,
    onLogout: () -> Unit,
    onOpenAdminHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    var allPlaylistsExpanded by remember { mutableStateOf(false) }
    var visibleTopHitsCount by remember { mutableIntStateOf(20) }

    val allPlaylistIds = remember {
        AmazonPlaylistsCatalog.HOME_SECTIONS
            .flatMap { it.playlistIds }
            .distinct()
    }

    val topHitsPool = remember(megaPlaylists, allSongs) {
        val seen = HashSet<String>()
        val result = ArrayList<Song>()
        val priorityIds = listOf(
            MegaPlaylistsCatalog.TELUGU.id,
            MegaPlaylistsCatalog.HINDI.id,
            MegaPlaylistsCatalog.TAMIL.id,
            MegaPlaylistsCatalog.ENGLISH.id
        )
        priorityIds.forEach { pid ->
            megaPlaylists[pid]?.songs.orEmpty().take(25).forEach { s ->
                if (seen.add(s.id)) result.add(s)
            }
        }
        allSongs.forEach { s ->
            if (seen.add(s.id)) result.add(s)
        }
        result
    }

    val visibleTopHits = remember(topHitsPool, visibleTopHitsCount) {
        topHitsPool.take(visibleTopHitsCount)
    }

    LaunchedEffect(listState, topHitsPool.size, visibleTopHitsCount) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .distinctUntilChanged()
            .collect { lastIndex ->
                val totalItems = listState.layoutInfo.totalItemsCount
                if (lastIndex != null &&
                    totalItems > 0 &&
                    lastIndex >= totalItems - 6 &&
                    visibleTopHitsCount < topHitsPool.size
                ) {
                    visibleTopHitsCount = (visibleTopHitsCount + 20).coerceAtMost(topHitsPool.size)
                }
            }
    }

    // Secret 5-tap detector on R4music logo for Admin Sunny (invisible to normal users)
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastSecretTapMs by remember { mutableLongStateOf(0L) }
    fun handleLogoSecretTap() {
        val now = System.currentTimeMillis()
        secretTapCount = if (now - lastSecretTapMs <= 1600L) secretTapCount + 1 else 1
        lastSecretTapMs = now
        if (secretTapCount >= 5) {
            secretTapCount = 0
            onOpenAdminHidden()
        }
    }

    val pullRefreshState = rememberPullToRefreshState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        PullToRefreshBox(
            isRefreshing = catalogLoading && topHitsPool.isNotEmpty(),
            onRefresh = onRefreshCatalog,
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullRefreshState,
                    isRefreshing = catalogLoading && topHitsPool.isNotEmpty(),
                    containerColor = GlassSurfaceSolid,
                    color = NeonGreen,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 132.dp)
                )
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 138.dp, bottom = 190.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("home_lazy_column")
            ) {
                // Admin Broadcast Banner
                if (broadcastMessage.isNotBlank()) {
                    item(key = "admin_broadcast_banner") {
                        GlassCard(
                            cornerRadius = 20.dp,
                            isActive = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("admin_broadcast_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(GreenGlassFill)
                                        .border(1.2.dp, GreenGlassBorder, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Campaign,
                                        contentDescription = "Announcement",
                                        tint = NeonGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "R4MUSIC ANNOUNCEMENT",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = NeonGreen
                                    )
                                    Text(
                                        text = broadcastMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextWhite
                                    )
                                }
                            }
                        }
                    }
                }

                // SECTION 1: Continue Where You Left Off
                if (resumeState != null) {
                    item(key = "resume_top_bar") {
                        val isCurrentlyPlayingSame =
                            playerState.currentSong?.id == resumeState.lastSongId && playerState.playing
                        val displayPosSec = if (playerState.currentSong?.id == resumeState.lastSongId) {
                            (playerState.positionMs / 1000L).coerceAtLeast(0L)
                        } else {
                            resumeState.currentTimeSec
                        }
                        val displayDurSec =
                            if (playerState.currentSong?.id == resumeState.lastSongId && playerState.durationMs > 0L) {
                                (playerState.durationMs / 1000L).coerceAtLeast(resumeState.durationSec)
                            } else {
                                resumeState.durationSec.coerceAtLeast(1L)
                            }

                        ContinueWhereYouLeftOffGlassCard(
                            resumeState = resumeState,
                            currentPosSec = displayPosSec,
                            durationSec = displayDurSec,
                            isCurrentlyPlaying = isCurrentlyPlayingSame,
                            onResumeClick = onResumeSavedPlayback,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // SECTION 2: Quick Picks (Telugu, Hindi, Tamil, English)
                item(key = "quick_picks_grid") {
                    QuickPicksGlassGrid(
                        megaPlaylists = megaPlaylists,
                        onOpenPlaylist = onOpenMegaPlaylist,
                        onPlayPlaylist = onPlayMegaPlaylist,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // SECTION 3: All Playlists
                item(key = "home_section_sec_all_playlists") {
                    AllPlaylistsGlassSection(
                        playlistIds = allPlaylistIds,
                        megaPlaylists = megaPlaylists,
                        isExpanded = allPlaylistsExpanded,
                        onToggleExpand = { allPlaylistsExpanded = !allPlaylistsExpanded },
                        onOpenPlaylist = onOpenMegaPlaylist,
                        onQuickPlay = onPlayMegaPlaylist
                    )
                }

                // SECTION 4: Top Hits
                item(key = "top_hits_header") {
                    GlassSectionHeader(
                        title = "Top Hits",
                        actionLabel = if (topHitsPool.isNotEmpty()) "${topHitsPool.size} songs" else null,
                        onActionClick = {
                            topHitsPool.firstOrNull()?.let { onPlaySong(it, topHitsPool) }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                if (visibleTopHits.isEmpty() && catalogLoading) {
                    items(6) {
                        GlassSongRowSkeleton(
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    itemsIndexed(
                        items = visibleTopHits,
                        key = { _, song -> "home_top_${song.id}" }
                    ) { _, song ->
                        SongRowItem(
                            song = song,
                            isCurrent = playerState.currentSong?.id == song.id,
                            isPlaying = playerState.currentSong?.id == song.id && playerState.playing,
                            isLiked = song.id in profile.likedSongIds,
                            isDownloaded = song.id in profile.downloadedSongIds,
                            onPlayClick = { onPlaySong(song, topHitsPool) },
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

                // Brand Footer with hidden 5-tap admin access
                item(key = "home_brand_footer") {
                    R4MusicFooter(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { handleLogoSecretTap() }
                            )
                    )
                }
            }
        }

        // Frosted Glass Sticky Top Header
        GlassStickyHeader(
            userName = loggedInUserName.ifBlank { profile.displayName },
            onOpenSearch = onOpenSearch,
            onOpenLiked = onOpenLiked,
            onLogout = onLogout,
            onLogoTap = { handleLogoSecretTap() },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun GlassStickyHeader(
    userName: String,
    onOpenSearch: () -> Unit,
    onOpenLiked: () -> Unit,
    onLogout: () -> Unit,
    onLogoTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GlassHeaderFill)
            .testTag("sticky_glass_header")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Row 1: R4music White + Neon Green Dot logo | "Hi, [Name]" + Glass Logout
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                R4MusicLogo(
                    compact = true,
                    showTagline = true,
                    badgeSize = 34.dp,
                    titleFontSize = 19.sp,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onLogoTap
                        )
                        .testTag("home_logo")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(BlueGlassFill)
                            .border(1.dp, BlueGlassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("home_user_greeting")
                    ) {
                        Text(
                            text = "Hi, $userName",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GlassFill)
                            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                            .clickable(onClick = onLogout)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("header_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Logout",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Logout",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = TextWhite
                        )
                    }
                }
            }

            // Row 2: Frosted Glass Search Bar (Primary Blue icon) + Neon Green Heart Liked shortcut
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassFill)
                        .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenSearch)
                        .padding(horizontal = 14.dp)
                        .testTag("header_search_bar"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search songs and artists",
                            tint = PrimaryBlue,
                            modifier = Modifier.size(21.dp)
                        )
                        Text(
                            text = "Search songs, artists...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(GreenGlassFill)
                        .border(1.2.dp, GreenGlassBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenLiked)
                        .testTag("header_liked_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = "Liked Songs",
                        tint = NeonGreen,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = GlassBorder)
    }
}

@Composable
private fun ContinueWhereYouLeftOffGlassCard(
    resumeState: ResumePlaybackState,
    currentPosSec: Long,
    durationSec: Long,
    isCurrentlyPlaying: Boolean,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (durationSec > 0L) {
        (currentPosSec.toFloat() / durationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val timeText = "${formatDuration(currentPosSec)} / ${formatDuration(durationSec)}"

    GlassCard(
        cornerRadius = 20.dp,
        isActive = true,
        onClick = onResumeClick,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("resume_where_you_left_bar")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassSurfaceSolid)
                        .border(1.2.dp, PrimaryBlue.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                ) {
                    if (resumeState.lastSongCoverUrl.isNotBlank()) {
                        R4CoverImage(
                            url = resumeState.lastSongCoverUrl,
                            contentDescription = resumeState.lastSongTitle,
                            sizePx = 200,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CONTINUE LISTENING",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = NeonGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = resumeState.lastSongTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(timeText)
                            if (resumeState.lastPlaylistName.isNotBlank()) {
                                append(" • ")
                                append(resumeState.lastPlaylistName)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ArtistLightBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                GradientPillButton(
                    onClick = onResumeClick,
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("resume_play_button")
                ) {
                    if (isCurrentlyPlaying) {
                        LimeEqualizerBars(
                            isPlaying = true,
                            barCount = 3,
                            barWidth = 2.dp,
                            maxHeight = 12.dp,
                            spacing = 2.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isCurrentlyPlaying) "Playing" else "Resume",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextOnNeon
                    )
                    if (!isCurrentlyPlaying) {
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Resume ${resumeState.lastSongTitle}",
                            tint = TextOnNeon,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            NeonGradientProgressBar(progress = progress, height = 4.dp)
        }
    }
}

private data class QuickPickTileConfig(
    val label: String,
    val subtitle: String,
    val spec: MegaPlaylistSpec
)

@Composable
private fun QuickPicksGlassGrid(
    megaPlaylists: Map<String, MegaPlaylistState>,
    onOpenPlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tiles = remember {
        listOf(
            QuickPickTileConfig("Telugu", "All Time Hits", MegaPlaylistsCatalog.TELUGU),
            QuickPickTileConfig("Hindi", "All Time Hits", MegaPlaylistsCatalog.HINDI),
            QuickPickTileConfig("Tamil", "All Time Hits", MegaPlaylistsCatalog.TAMIL),
            QuickPickTileConfig("English", "Global Hits", MegaPlaylistsCatalog.ENGLISH)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.testTag("quick_picks_section")
    ) {
        GlassSectionHeader(
            title = "Quick Picks",
            actionLabel = null,
            onActionClick = null
        )

        tiles.chunked(2).forEach { rowTiles ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowTiles.forEach { tile ->
                    val state = megaPlaylists[tile.spec.id]
                    QuickPickGlassTile(
                        config = tile,
                        coverUrl = state?.coverUrl.orEmpty(),
                        songCount = state?.songs?.size ?: 0,
                        onOpen = { onOpenPlaylist(tile.spec.id) },
                        onPlay = { onPlayPlaylist(tile.spec.id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickPickGlassTile(
    config: QuickPickTileConfig,
    coverUrl: String,
    songCount: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        onClick = onOpen,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier
            .height(84.dp)
            .testTag("quick_pick_${config.label.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassSurfaceSolid)
                    .border(1.dp, PrimaryBlue.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            ) {
                if (coverUrl.isNotBlank()) {
                    R4CoverImage(
                        url = coverUrl,
                        contentDescription = "${config.label} Hits",
                        sizePx = 200,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = config.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (songCount > 0) "$songCount+ hits" else config.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ArtistLightBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Green glass circle Play button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GreenGlassFill)
                    .border(1.2.dp, GreenGlassBorder, CircleShape)
                    .clickable(onClick = onPlay)
                    .testTag("quick_pick_play_${config.label.lowercase()}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Play ${config.label} Hits",
                    tint = NeonGreen,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun AllPlaylistsGlassSection(
    playlistIds: List<String>,
    megaPlaylists: Map<String, MegaPlaylistState>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onQuickPlay: (String) -> Unit
) {
    val rowState = rememberLazyListState()
    val snapFling = rememberSnapFlingBehavior(lazyListState = rowState)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag("home_section_sec_all_playlists")
    ) {
        GlassSectionHeader(
            title = "All Playlists",
            actionLabel = if (isExpanded) "Less" else "See All >",
            onActionClick = onToggleExpand,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        if (isExpanded) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                playlistIds.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { playlistId ->
                            val spec = AmazonPlaylistsCatalog.findSpecById(playlistId)
                            val state = megaPlaylists[playlistId]
                                ?: spec?.let { MegaPlaylistState(spec = it, isLoading = true) }
                            if (state != null) {
                                if (state.isLoading && state.songs.isEmpty() && state.coverUrl.isBlank()) {
                                    GlassPlaylistCardSkeleton(modifier = Modifier.weight(1f))
                                } else {
                                    GlassPlaylistSquareCard(
                                        state = state,
                                        onOpen = { onOpenPlaylist(playlistId) },
                                        onQuickPlay = { onQuickPlay(playlistId) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            LazyRow(
                state = rowState,
                flingBehavior = snapFling,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.testTag("all_playlists_snap_row")
            ) {
                items(
                    items = playlistIds,
                    key = { id -> "all_pl_$id" }
                ) { playlistId ->
                    val spec = AmazonPlaylistsCatalog.findSpecById(playlistId)
                    val state = megaPlaylists[playlistId]
                        ?: spec?.let { MegaPlaylistState(spec = it, isLoading = true) }
                    if (state != null) {
                        if (state.isLoading && state.songs.isEmpty() && state.coverUrl.isBlank()) {
                            GlassPlaylistCardSkeleton()
                        } else {
                            GlassPlaylistSquareCard(
                                state = state,
                                onOpen = { onOpenPlaylist(playlistId) },
                                onQuickPlay = { onQuickPlay(playlistId) },
                                modifier = Modifier.width(168.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassPlaylistSquareCard(
    state: MegaPlaylistState,
    onOpen: () -> Unit,
    onQuickPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = remember(state.spec.id) { AmazonPlaylistsCatalog.visualFor(state.spec.id) }
    val dynamicArtists = remember(state.songs) {
        val names = state.songs
            .mapNotNull { it.artistName.takeIf { n -> n.isNotBlank() && n != "Unknown Artist" } }
            .distinct()
            .take(3)
        if (names.size >= 2) names.joinToString(", ") + "..." else visual.artistsCaption
    }

    GlassCard(
        cornerRadius = 20.dp,
        onClick = onOpen,
        contentPadding = PaddingValues(10.dp),
        modifier = modifier.testTag("playlist_card_sec_all_playlists_${state.spec.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassSurfaceSolid)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            ) {
                if (state.coverUrl.isNotBlank()) {
                    R4CoverImage(
                        url = state.coverUrl,
                        contentDescription = state.spec.title,
                        sizePx = 200,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(PrimaryBlue.copy(alpha = 0.35f), GlassSurfaceSolid)
                                )
                            )
                            .padding(12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = state.spec.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Green Glass Circle Play Button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(NeonGreen.copy(alpha = 0.32f), GlassHeaderFill)
                            )
                        )
                        .border(1.4.dp, GreenGlassBorder, CircleShape)
                        .clickable(onClick = onQuickPlay)
                        .testTag("playlist_quick_play_sec_all_playlists_${state.spec.id}")
                ) {
                    if (state.isLoading && state.songs.isEmpty()) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = NeonGreen
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play ${state.spec.title}",
                            tint = NeonGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = state.spec.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (state.songs.isNotEmpty()) "${state.songs.size}+ songs • $dynamicArtists" else dynamicArtists,
                style = MaterialTheme.typography.bodySmall,
                color = ArtistLightBlue,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
