package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.firebase.AiMusicRepository
import com.example.local.LocalAuthManager
import com.example.local.MusicRepository
import com.example.local.UserEntity
import com.example.model.AmazonPlaylistsCatalog
import com.example.model.MegaPlaylistState
import com.example.model.MegaPlaylistsCatalog
import com.example.model.Song
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.PlaylistPickerDialog
import com.example.ui.components.R4MusicSplashScreen
import com.example.ui.components.ReportSongDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.LockedOutScreen
import com.example.ui.screens.MegaPlaylistScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchDiscoverScreen
import com.example.ui.screens.UserLoginScreen
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.GlassBgStart
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassHeaderFill
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.viewmodel.TuneViewModel
import kotlinx.coroutines.launch

sealed interface TuneDestination {
    data object Home : TuneDestination
    data object Search : TuneDestination
    data object Library : TuneDestination
    data object Liked : TuneDestination
    data object AiStudio : TuneDestination
    data class MegaPlaylist(val playlistId: String) : TuneDestination
    data class Artist(val artistId: String) : TuneDestination
    data class Album(val albumId: String) : TuneDestination
    data object Profile : TuneDestination
    data object Auth : TuneDestination
}

private enum class BottomNavTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val destination: TuneDestination,
    val testTag: String
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home, TuneDestination.Home, "nav_home"),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search, TuneDestination.Search, "nav_search"),
    LIBRARY("Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, TuneDestination.Library, "nav_library"),
    LIKED("Liked", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, TuneDestination.Liked, "nav_liked")
}

private sealed interface SessionState {
    data object Loading : SessionState
    data class Authenticated(val user: UserEntity) : SessionState
}

@Composable
fun TuneAiRoot(
    isDarkTheme: Boolean,
    adminDeepLinkSignal: Int = 0,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val authManager = remember(context) { LocalAuthManager(context.applicationContext) }
    val currentUserId by authManager.currentUserIdFlow.collectAsStateWithLifecycle(initialValue = null)

    val sessionState by produceState<SessionState>(
        initialValue = SessionState.Loading,
        key1 = currentUserId
    ) {
        val activeUser = authManager.ensureActiveOrGuestUser()
        value = SessionState.Authenticated(activeUser)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassBgStart)
    ) {
        when (val session = sessionState) {
            SessionState.Loading -> {
                R4MusicSplashScreen()
            }

            is SessionState.Authenticated -> {
                val user = session.user
                key(user.userId) {
                    val viewModel: TuneViewModel = viewModel(
                        key = user.userId,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                TuneViewModel(
                                    appContext = app.applicationContext,
                                    repository = MusicRepository(app.applicationContext),
                                    aiRepository = AiMusicRepository(),
                                    currentUserId = user.userId,
                                    isAdmin = user.isAdmin,
                                    username = user.username,
                                    userDisplayName = user.displayName
                                )
                            }
                        }
                    )
                    TuneMainShell(
                        viewModel = viewModel,
                        authManager = authManager,
                        isDarkTheme = true,
                        adminDeepLinkSignal = adminDeepLinkSignal,
                        onToggleTheme = onToggleTheme
                    )
                }
            }
        }
    }
}

@Composable
private fun TuneMainShell(
    viewModel: TuneViewModel,
    authManager: LocalAuthManager,
    isDarkTheme: Boolean,
    adminDeepLinkSignal: Int,
    onToggleTheme: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onAppBackgrounded()
        }
    }

    val adminControlState by viewModel.adminControlState.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val playlistsState by viewModel.playlistsState.collectAsStateWithLifecycle()
    val songs by viewModel.allSongs.collectAsStateWithLifecycle()
    val megaPlaylists by viewModel.megaPlaylists.collectAsStateWithLifecycle()
    val resumeState by viewModel.resumeState.collectAsStateWithLifecycle()
    val newReleases by viewModel.newReleaseAlbums.collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists.collectAsStateWithLifecycle()
    val catalogLoading by viewModel.catalogLoading.collectAsStateWithLifecycle()
    val liveSearchSongs by viewModel.liveSearchSongs.collectAsStateWithLifecycle()
    val liveSearchLoading by viewModel.liveSearchLoading.collectAsStateWithLifecycle()
    val liveSearchError by viewModel.liveSearchError.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
    val detailSongs by viewModel.detailSongs.collectAsStateWithLifecycle()
    val detailLoading by viewModel.detailLoading.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val aiDjState by viewModel.aiDjState.collectAsStateWithLifecycle()
    val moodPlaylistState by viewModel.moodPlaylistState.collectAsStateWithLifecycle()
    val aiSearchState by viewModel.aiSearchState.collectAsStateWithLifecycle()
    val songStoryState by viewModel.songStoryState.collectAsStateWithLifecycle()
    val storySongId by viewModel.storySongId.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val playlists = (playlistsState as? UiState.Success)?.data ?: emptyList()

    var currentDest by remember { mutableStateOf<TuneDestination>(TuneDestination.Home) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var playlistPickerSong by remember { mutableStateOf<Song?>(null) }
    var reportDialogSong by remember { mutableStateOf<Song?>(null) }

    var showAdminPortal by remember { mutableStateOf(false) }
    var isAdminAuthenticated by remember { mutableStateOf(false) }

    LaunchedEffect(adminDeepLinkSignal) {
        if (adminDeepLinkSignal > 0) {
            showFullPlayer = false
            showAdminPortal = true
        }
    }

    LaunchedEffect(adminControlState.isCurrentUserBlocked) {
        if (adminControlState.isCurrentUserBlocked) {
            showFullPlayer = false
            viewModel.stopPlaybackForLock()
        }
    }

    val homeListState = rememberLazyListState()
    val searchListState = rememberLazyListState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    // GATE 1: Separate Admin Panel (/admin)
    if (showAdminPortal) {
        AdminPanelScreen(
            adminControlState = adminControlState,
            isAdminAuthenticated = isAdminAuthenticated,
            onAdminLoginSuccess = { isAdminAuthenticated = true },
            onAdminLogout = {
                isAdminAuthenticated = false
                showAdminPortal = false
            },
            onVerifyAdminLogin = { u, p -> viewModel.verifyAdminLogin(u, p) },
            onLockUser = { viewModel.lockManagedUser(it) },
            onUnlockUser = { viewModel.unlockManagedUser(it) },
            onRevealUserPassword = { viewModel.revealUserPasswordForAdmin(it) },
            onToggleAppLock = { viewModel.setAppLocked(it) },
            onSetBroadcastMessage = { viewModel.setBroadcastMessage(it) },
            onChangeAdminPassword = { oldP, newP -> viewModel.changeAdminPassword(oldP, newP) },
            onBack = { showAdminPortal = false }
        )
        return
    }

    // GATE 2: Global App Lock ON
    if (adminControlState.appLocked) {
        LockedOutScreen(
            isAppLocked = true,
            userName = adminControlState.loggedInUserName,
            onLogout = { viewModel.logoutUserAccount() },
            onOpenAdminHidden = { showAdminPortal = true }
        )
        return
    }

    // GATE 3: User Login / Signup Screen (Only Name + Password)
    if (!adminControlState.isLoggedIn) {
        UserLoginScreen(
            onLogin = { name, pass -> viewModel.loginUserAccount(name, pass) },
            onSignUp = { name, pass -> viewModel.signUpUserAccount(name, pass) },
            onOpenAdminHidden = { showAdminPortal = true }
        )
        return
    }

    // GATE 4: Individual User Locked by Admin
    if (adminControlState.isCurrentUserLocked) {
        LockedOutScreen(
            isAppLocked = false,
            userName = adminControlState.loggedInUserName,
            onLogout = {
                viewModel.logoutUserAccount()
                currentDest = TuneDestination.Home
            },
            onOpenAdminHidden = { showAdminPortal = true }
        )
        return
    }

    // MAIN BLUE + NEON GREEN GLASS R4MUSIC SHELL
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlassBgStart)
    ) {
        GlassBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 720.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = GlassHeaderFill,
                                modifier = Modifier.navigationBarsPadding()
                            ) {
                                Spacer(modifier = Modifier.height(12.dp))
                                BottomNavTab.entries.forEach { tab ->
                                    val selected = currentDest == tab.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentDest = tab.destination },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = NeonGreen,
                                            selectedTextColor = NeonGreen,
                                            unselectedIconColor = ArtistLightBlue,
                                            unselectedTextColor = ArtistLightBlue,
                                            indicatorColor = GreenGlassFill
                                        )
                                    )
                                }
                            }
                            VerticalDivider(thickness = 1.dp, color = GlassBorder)
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            AnimatedContent(
                                targetState = currentDest,
                                transitionSpec = {
                                    (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 24 }) togetherWith
                                        fadeOut(tween(160))
                                },
                                label = "r4musicScreenTransition"
                            ) { dest ->
                                when (dest) {
                                    TuneDestination.Home -> HomeScreen(
                                        megaPlaylists = megaPlaylists,
                                        allSongs = songs,
                                        resumeState = resumeState,
                                        playerState = playerState,
                                        catalogLoading = catalogLoading,
                                        profile = profile,
                                        loggedInUserName = adminControlState.loggedInUserName,
                                        broadcastMessage = adminControlState.broadcastMessage,
                                        listState = homeListState,
                                        onResumeSavedPlayback = { viewModel.resumeFromSavedState() },
                                        onRefreshCatalog = { viewModel.refreshCatalog(showToastOnSuccess = true) },
                                        onOpenSearch = { currentDest = TuneDestination.Search },
                                        onOpenLiked = { currentDest = TuneDestination.Liked },
                                        onOpenMegaPlaylist = { playlistId ->
                                            viewModel.ensureMegaPlaylistLoaded(playlistId)
                                            currentDest = TuneDestination.MegaPlaylist(playlistId)
                                        },
                                        onPlayMegaPlaylist = { playlistId ->
                                            viewModel.playMegaPlaylist(playlistId, shuffle = false)
                                            currentDest = TuneDestination.MegaPlaylist(playlistId)
                                        },
                                        onPlaySong = { s, q -> viewModel.playSong(s, q, playlistName = "Top Hits") },
                                        onToggleLike = { viewModel.toggleLikeSong(it) },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onAddToPlaylist = { playlistPickerSong = it },
                                        onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                        onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                        onReportSong = { reportDialogSong = it },
                                        onLogout = {
                                            showFullPlayer = false
                                            viewModel.logoutUserAccount()
                                            currentDest = TuneDestination.Home
                                        },
                                        onOpenAdminHidden = {
                                            showFullPlayer = false
                                            showAdminPortal = true
                                        }
                                    )

                                    is TuneDestination.MegaPlaylist -> {
                                        val spec = AmazonPlaylistsCatalog.findSpecById(dest.playlistId)
                                            ?: MegaPlaylistsCatalog.TELUGU
                                        val playlistState = megaPlaylists[spec.id] ?: MegaPlaylistState(spec = spec)
                                        MegaPlaylistScreen(
                                            playlistState = playlistState,
                                            profile = profile,
                                            playerState = playerState,
                                            onBack = { currentDest = TuneDestination.Home },
                                            onEnsureLoaded = { viewModel.ensureMegaPlaylistLoaded(spec.id) },
                                            onLoadMore = { viewModel.loadMoreMegaPlaylist(spec.id) },
                                            onPlayAll = { viewModel.playMegaPlaylist(spec.id, shuffle = false) },
                                            onShufflePlay = { viewModel.playMegaPlaylist(spec.id, shuffle = true) },
                                            onPlaySong = { song ->
                                                viewModel.playMegaPlaylist(
                                                    playlistId = spec.id,
                                                    startSong = song,
                                                    shuffle = playerState.shuffleEnabled
                                                )
                                            },
                                            onToggleLike = { viewModel.toggleLikeSong(it) },
                                            onAddToQueue = { viewModel.addToQueue(it) },
                                            onAddToPlaylist = { playlistPickerSong = it },
                                            onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                            onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                            onReportSong = { reportDialogSong = it }
                                        )
                                    }

                                    TuneDestination.Search -> {
                                        BackHandler { currentDest = TuneDestination.Home }
                                        SearchDiscoverScreen(
                                            songs = songs,
                                            liveSearchSongs = liveSearchSongs,
                                            liveSearchLoading = liveSearchLoading,
                                            liveSearchError = liveSearchError,
                                            recentSearches = recentSearches,
                                            profile = profile,
                                            playerState = playerState,
                                            aiSearchState = aiSearchState,
                                            listState = searchListState,
                                            onLiveSearch = { viewModel.searchLiveSaavn(it) },
                                            onRecordRecentSearch = { viewModel.recordRecentSearch(it) },
                                            onRemoveRecentSearch = { viewModel.removeRecentSearch(it) },
                                            onClearRecentSearches = { viewModel.clearRecentSearches() },
                                            onRefreshCatalog = { viewModel.refreshCatalog(showToastOnSuccess = true) },
                                            onRunAiSearch = { viewModel.runAiSearch(it) },
                                            onClearAiSearch = { viewModel.clearAiSearch() },
                                            onOpenAiDj = { currentDest = TuneDestination.AiStudio },
                                            onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                            onToggleLike = { viewModel.toggleLikeSong(it) },
                                            onAddToQueue = { viewModel.addToQueue(it) },
                                            onAddToPlaylist = { playlistPickerSong = it },
                                            onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                            onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                            onReportSong = { reportDialogSong = it },
                                            onOpenAdminHidden = {
                                                showFullPlayer = false
                                                showAdminPortal = true
                                            }
                                        )
                                    }

                                    TuneDestination.Library -> {
                                        BackHandler { currentDest = TuneDestination.Home }
                                        LibraryScreen(
                                            songs = songs,
                                            topArtists = topArtists,
                                            profile = profile,
                                            playlistsState = playlistsState,
                                            playerState = playerState,
                                            initialTab = 0,
                                            onCreatePlaylist = { t, d -> viewModel.createPlaylist(t, d) },
                                            onUpdatePlaylist = { pl, t, d, ids -> viewModel.updatePlaylist(pl, t, d, ids) },
                                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                            onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                            onToggleLike = { viewModel.toggleLikeSong(it) },
                                            onAddToQueue = { viewModel.addToQueue(it) },
                                            onAddToPlaylist = { playlistPickerSong = it },
                                            onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                            onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                            onReportSong = { reportDialogSong = it }
                                        )
                                    }

                                    TuneDestination.Liked -> {
                                        BackHandler { currentDest = TuneDestination.Home }
                                        LibraryScreen(
                                            songs = songs,
                                            topArtists = topArtists,
                                            profile = profile,
                                            playlistsState = playlistsState,
                                            playerState = playerState,
                                            initialTab = 1,
                                            onCreatePlaylist = { t, d -> viewModel.createPlaylist(t, d) },
                                            onUpdatePlaylist = { pl, t, d, ids -> viewModel.updatePlaylist(pl, t, d, ids) },
                                            onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                            onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                            onToggleLike = { viewModel.toggleLikeSong(it) },
                                            onAddToQueue = { viewModel.addToQueue(it) },
                                            onAddToPlaylist = { playlistPickerSong = it },
                                            onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                            onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                            onReportSong = { reportDialogSong = it }
                                        )
                                    }

                                    TuneDestination.AiStudio -> {
                                        BackHandler { currentDest = TuneDestination.Home }
                                        AiStudioScreen(
                                            songs = songs,
                                            profile = profile,
                                            playerState = playerState,
                                            aiDjState = aiDjState,
                                            moodPlaylistState = moodPlaylistState,
                                            onRunAiDj = { viewModel.runAiDj(it, autoPlay = true) },
                                            onGenerateMoodPlaylist = { viewModel.generateMoodPlaylist(it) },
                                            onSaveAiPlaylist = { viewModel.saveAiPlaylistToLibrary(it) },
                                            onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                            onToggleLike = { viewModel.toggleLikeSong(it) },
                                            onAddToQueue = { viewModel.addToQueue(it) },
                                            onAddToPlaylist = { playlistPickerSong = it },
                                            onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                            onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                            onReportSong = { reportDialogSong = it }
                                        )
                                    }

                                    is TuneDestination.Artist -> ArtistDetailScreen(
                                        artistId = dest.artistId,
                                        artist = topArtists.find { it.id == dest.artistId },
                                        songs = songs,
                                        detailSongs = detailSongs,
                                        detailLoading = detailLoading,
                                        allAlbums = newReleases,
                                        profile = profile,
                                        playerState = playerState,
                                        onLoadArtistSongs = { id, name -> viewModel.loadArtistSongs(id, name) },
                                        onBack = { currentDest = TuneDestination.Home },
                                        onToggleFollow = { viewModel.toggleFollowArtist(it) },
                                        onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                        onToggleLike = { viewModel.toggleLikeSong(it) },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onAddToPlaylist = { playlistPickerSong = it },
                                        onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                        onOpenAlbum = { currentDest = TuneDestination.Album(it) },
                                        onReportSong = { reportDialogSong = it }
                                    )

                                    is TuneDestination.Album -> AlbumDetailScreen(
                                        albumId = dest.albumId,
                                        album = newReleases.find { it.id == dest.albumId },
                                        songs = songs,
                                        detailSongs = detailSongs,
                                        detailLoading = detailLoading,
                                        profile = profile,
                                        playerState = playerState,
                                        onLoadAlbumSongs = { albumObj -> viewModel.loadAlbumSongs(albumObj) },
                                        onBack = { currentDest = TuneDestination.Home },
                                        onPlaySong = { s, q -> viewModel.playSong(s, q) },
                                        onToggleLike = { viewModel.toggleLikeSong(it) },
                                        onAddToQueue = { viewModel.addToQueue(it) },
                                        onAddToPlaylist = { playlistPickerSong = it },
                                        onDownloadSong = { viewModel.toggleDownloadSong(it) },
                                        onOpenArtist = { currentDest = TuneDestination.Artist(it) },
                                        onReportSong = { reportDialogSong = it }
                                    )

                                    TuneDestination.Profile -> ProfileScreen(
                                        profile = profile,
                                        playlistCount = playlists.size,
                                        isDarkTheme = true,
                                        isAdmin = false,
                                        onBack = { currentDest = TuneDestination.Home },
                                        onUpdateUsername = { viewModel.updateUsername(it) },
                                        onToggleTheme = onToggleTheme,
                                        onOpenAdmin = {},
                                        onOpenAuth = { currentDest = TuneDestination.Auth },
                                        onSignOut = {
                                            scope.launch {
                                                viewModel.logoutUserAccount()
                                                currentDest = TuneDestination.Home
                                            }
                                        }
                                    )

                                    TuneDestination.Auth -> AuthScreen(
                                        authManager = authManager,
                                        onBack = { currentDest = TuneDestination.Home },
                                        onAuthSuccess = { currentDest = TuneDestination.Home }
                                    )
                                }
                            }

                            // Frosted Glass Mini Player + Floating Glass Bottom Navigation Bar
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                            ) {
                                if (playerState.currentSong != null) {
                                    MiniPlayerBar(
                                        playerState = playerState,
                                        isLiked = playerState.currentSong?.id in profile.likedSongIds,
                                        onExpand = { showFullPlayer = true },
                                        onTogglePlayPause = { viewModel.togglePlayPause() },
                                        onNext = { viewModel.playNext() },
                                        onToggleLike = {
                                            playerState.currentSong?.let { viewModel.toggleLikeSong(it.id) }
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                if (!useRail) {
                                    GlassBottomNavigationBar(
                                        currentDest = currentDest,
                                        onSelectTab = { currentDest = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smooth Slide-Up Full-Screen Blue + Neon Green Glass Player Overlay
        AnimatedVisibility(
            visible = showFullPlayer && playerState.currentSong != null,
            enter = slideInVertically(tween(300)) { it } + fadeIn(tween(240)),
            exit = slideOutVertically(tween(250)) { it } + fadeOut(tween(200))
        ) {
            BackHandler { showFullPlayer = false }
            NowPlayingSheet(
                playerState = playerState,
                profile = profile,
                songStoryState = songStoryState,
                storySongId = storySongId,
                onDismiss = { showFullPlayer = false },
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.playNext() },
                onPrevious = { viewModel.playPrevious() },
                onSeek = { ms, live -> viewModel.seekTo(ms, isLiveScrub = live) },
                onVolumeChange = { viewModel.setVolume(it) },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onToggleEnhance = { viewModel.toggleEnhance() },
                onSelectSoundMode = { viewModel.selectSoundMode(it) },
                onSelectEqPreset = { viewModel.selectEqPreset(it) },
                onEqBandChange = { idx, db -> viewModel.setEqBand(idx, db) },
                onUpdateEnhancerSettings = { viewModel.updateEnhancerSettings(it) },
                onToggleLike = { viewModel.toggleLikeSong(it) },
                onToggleDownload = { viewModel.toggleDownloadSong(it) },
                onAddToPlaylist = { playlistPickerSong = it },
                onOpenArtist = { artistId ->
                    showFullPlayer = false
                    currentDest = TuneDestination.Artist(artistId)
                },
                onOpenAlbum = { albumId ->
                    showFullPlayer = false
                    currentDest = TuneDestination.Album(albumId)
                },
                onRequestAiStory = { viewModel.loadAiSongStory(it) },
                onPlayFromQueue = { viewModel.playSong(it, playerState.queue) },
                onReportSong = { reportDialogSong = it }
            )
        }
    }

    playlistPickerSong?.let { song ->
        PlaylistPickerDialog(
            song = song,
            playlists = playlists,
            onDismiss = { playlistPickerSong = null },
            onSelectPlaylist = { pl -> viewModel.addSongToPlaylist(pl, song) },
            onCreateNewPlaylist = { name -> viewModel.createPlaylist(name, "Created in R4music", listOf(song.id)) }
        )
    }

    reportDialogSong?.let { song ->
        ReportSongDialog(
            song = song,
            onDismiss = { reportDialogSong = null },
            onSubmit = { reason -> viewModel.submitReport(song, reason) }
        )
    }
}

/**
 * Frosted Glass Floating Bottom Navigation Bar with Neon Green active glow indicator.
 */
@Composable
private fun GlassBottomNavigationBar(
    currentDest: TuneDestination,
    onSelectTab: (TuneDestination) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(GlassHeaderFill)
            .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
            .testTag("glass_bottom_nav")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            BottomNavTab.entries.forEach { tab ->
                val selected = currentDest == tab.destination
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) GreenGlassFill else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) GreenGlassBorder else Color.Transparent,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelectTab(tab.destination) }
                        .padding(vertical = 6.dp)
                        .testTag(tab.testTag)
                ) {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                        tint = if (selected) NeonGreen else ArtistLightBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) NeonGreen else ArtistLightBlue
                    )
                }
            }
        }
    }
}
