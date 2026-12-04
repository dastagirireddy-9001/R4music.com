package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.TuneAudioPlayer
import com.example.firebase.AiDjResult
import com.example.firebase.AiMusicRepository
import com.example.firebase.AiPlaylistResult
import com.example.firebase.AiSearchResult
import com.example.local.AdminControlState
import com.example.local.AdminControlStorage
import com.example.local.ManagedUserRecord
import com.example.local.MegaPlaylistLocalCache
import com.example.local.MusicRepository
import com.example.local.ResumeStateStorage
import com.example.local.UserAuthOutcome
import com.example.model.Album
import com.example.model.AmazonPlaylistsCatalog
import com.example.model.Artist
import com.example.model.AudioEnhancerSettings
import com.example.model.EqPreset
import com.example.model.MegaPlaylistSpec
import com.example.model.MegaPlaylistState
import com.example.model.MegaPlaylistsCatalog
import com.example.model.PlayerUiState
import com.example.model.Playlist
import com.example.model.RepeatMode
import com.example.model.ResumePlaybackState
import com.example.model.Song
import com.example.model.SongReport
import com.example.model.SoundMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.network.SaavnApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import kotlin.random.Random

private const val TAG = "TuneViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class TuneViewModel(
    private val appContext: Context,
    private val repository: MusicRepository,
    private val aiRepository: AiMusicRepository,
    private val currentUserId: String,
    val isAdmin: Boolean,
    private val username: String,
    private val userDisplayName: String
) : ViewModel() {

    private var consecutivePlaybackErrors = 0

    private val audioPlayer = TuneAudioPlayer(appContext, viewModelScope).apply {
        onTrackEnded = { handleTrackEnded() }
        onTrackPrepared = { consecutivePlaybackErrors = 0 }
        onTrackError = { handleTrackErrorSilently() }
        onPlaybackPaused = { saveResumeStateNow(syncCommit = true) }
        onSeekCompleted = { saveResumeStateNow(syncCommit = false) }
    }

    val playerState: StateFlow<PlayerUiState> = audioPlayer.state

    private val resumeStorage = ResumeStateStorage(appContext)
    private val adminControlStorage = AdminControlStorage.getInstance(appContext)
    val adminControlState: StateFlow<AdminControlState> = adminControlStorage.state

    private val _resumeState = MutableStateFlow<ResumePlaybackState?>(null)
    val resumeState: StateFlow<ResumePlaybackState?> = _resumeState.asStateFlow()

    private val _recentlyPlayedSongs = MutableStateFlow<List<Song>>(emptyList())
    val recentlyPlayedSongs: StateFlow<List<Song>> = _recentlyPlayedSongs.asStateFlow()

    private val localPlayBump = MutableStateFlow<Map<String, Long>>(emptyMap())

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Live Saavn Home State
    private val _trendingTeluguSongs = MutableStateFlow<List<Song>>(emptyList())
    val trendingTeluguSongs: StateFlow<List<Song>> = _trendingTeluguSongs.asStateFlow()

    private val _newReleaseAlbums = MutableStateFlow<List<Album>>(emptyList())
    val newReleaseAlbums: StateFlow<List<Album>> = _newReleaseAlbums.asStateFlow()

    private val _hindiHitsSongs = MutableStateFlow<List<Song>>(emptyList())
    val hindiHitsSongs: StateFlow<List<Song>> = _hindiHitsSongs.asStateFlow()

    private val _topArtists = MutableStateFlow<List<Artist>>(emptyList())
    val topArtists: StateFlow<List<Artist>> = _topArtists.asStateFlow()

    private val _catalogLoading = MutableStateFlow(true)
    val catalogLoading: StateFlow<Boolean> = _catalogLoading.asStateFlow()

    private val _catalogError = MutableStateFlow<String?>(null)
    val catalogError: StateFlow<String?> = _catalogError.asStateFlow()

    private val allCatalogSpecs: List<MegaPlaylistSpec> =
        AmazonPlaylistsCatalog.UNIQUE_SPECS + MegaPlaylistsCatalog.ALL

    private val megaCache = MegaPlaylistLocalCache(appContext)
    private val playlistFetchSemaphore = Semaphore(4)

    private val _megaPlaylists = MutableStateFlow<Map<String, MegaPlaylistState>>(
        allCatalogSpecs.associate { spec ->
            spec.id to MegaPlaylistState(spec = spec, isLoading = true)
        }
    )
    val megaPlaylists: StateFlow<Map<String, MegaPlaylistState>> = _megaPlaylists.asStateFlow()

    private val _activeMegaPlaylistId = MutableStateFlow<String?>(null)
    val activeMegaPlaylistId: StateFlow<String?> = _activeMegaPlaylistId.asStateFlow()

    private val _activePlaylistName = MutableStateFlow<String>("")
    val activePlaylistName: StateFlow<String> = _activePlaylistName.asStateFlow()

    // Live Saavn Search State
    private val _liveSearchSongs = MutableStateFlow<List<Song>>(emptyList())
    val liveSearchSongs: StateFlow<List<Song>> = _liveSearchSongs.asStateFlow()

    private val _liveSearchLoading = MutableStateFlow(false)
    val liveSearchLoading: StateFlow<Boolean> = _liveSearchLoading.asStateFlow()

    private val _liveSearchError = MutableStateFlow<String?>(null)
    val liveSearchError: StateFlow<String?> = _liveSearchError.asStateFlow()

    private val searchPrefs by lazy {
        appContext.getSharedPreferences("tune_recent_searches", Context.MODE_PRIVATE)
    }

    private val _recentSearches = MutableStateFlow<List<String>>(loadRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private fun loadRecentSearches(): List<String> {
        val raw = searchPrefs.getString("queries", "").orEmpty()
        if (raw.isBlank()) {
            return listOf("Anirudh", "Arijit Singh", "Thaman S", "DSP", "SPB Telugu")
        }
        return raw.split("||").map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
    }

    fun recordRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        val updated = (listOf(clean) + _recentSearches.value.filterNot { it.equals(clean, ignoreCase = true) }).take(10)
        _recentSearches.value = updated
        searchPrefs.edit().putString("queries", updated.joinToString("||")).apply()
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it.equals(query, ignoreCase = true) }
        _recentSearches.value = updated
        searchPrefs.edit().putString("queries", updated.joinToString("||")).apply()
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
        searchPrefs.edit().remove("queries").apply()
    }

    // Live Artist / Album Detail Songs
    private val _detailSongs = MutableStateFlow<List<Song>>(emptyList())
    val detailSongs: StateFlow<List<Song>> = _detailSongs.asStateFlow()

    private val _detailLoading = MutableStateFlow(false)
    val detailLoading: StateFlow<Boolean> = _detailLoading.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            UiState.Success(
                profile ?: UserProfile(
                    userId = currentUserId,
                    username = username,
                    displayName = userDisplayName,
                    isAdmin = isAdmin
                )
            )
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", error)
            emit(UiState.Error(error.message ?: "Failed to load user profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val playlistsState: StateFlow<UiState<List<Playlist>>> = repository.observePlaylists(currentUserId)
        .map<List<Playlist>, UiState<List<Playlist>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing playlists", error)
            emit(UiState.Error(error.message ?: "Failed to load playlists"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val cachedRoomSongs: StateFlow<List<Song>> = repository.observePublishedSongs()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Cached songs stream error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val megaCombinedSongs: StateFlow<List<Song>> = _megaPlaylists
        .map { map ->
            val seen = HashSet<String>()
            val merged = mutableListOf<Song>()
            allCatalogSpecs.forEach { spec ->
                map[spec.id]?.songs.orEmpty().forEach { s ->
                    if (seen.add(s.id)) merged.add(s)
                }
            }
            merged
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val allSongs: StateFlow<List<Song>> = combine(
        megaCombinedSongs,
        _trendingTeluguSongs,
        _hindiHitsSongs,
        _liveSearchSongs,
        _detailSongs,
        cachedRoomSongs,
        localPlayBump
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val mega = arr[0] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val telugu = arr[1] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val hindi = arr[2] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val searched = arr[3] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val details = arr[4] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val room = arr[5] as List<Song>
        @Suppress("UNCHECKED_CAST")
        val bumps = arr[6] as Map<String, Long>

        val byId = linkedMapOf<String, Song>()
        (mega + telugu + hindi + searched + details + room).forEach { s ->
            if (!byId.containsKey(s.id)) {
                byId[s.id] = s
            }
        }
        byId.values.map { s ->
            val bump = bumps[s.id] ?: 0L
            if (bump > 0L) s.copy(playCount = s.playCount + bump) else s
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val reportsState: StateFlow<List<SongReport>> = repository.observeReports(currentUserId, isAdmin)
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Reports stream error", error)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminUsersState: StateFlow<List<UserProfile>> = if (isAdmin) {
        repository.observeAllUsersForAdmin()
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Admin users stream error", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    } else {
        MutableStateFlow<List<UserProfile>>(emptyList()).asStateFlow()
    }

    private val _aiDjState = MutableStateFlow<UiState<AiDjResult?>>(UiState.Success(null))
    val aiDjState: StateFlow<UiState<AiDjResult?>> = _aiDjState.asStateFlow()

    private val _moodPlaylistState = MutableStateFlow<UiState<AiPlaylistResult?>>(UiState.Success(null))
    val moodPlaylistState: StateFlow<UiState<AiPlaylistResult?>> = _moodPlaylistState.asStateFlow()

    private val _aiSearchState = MutableStateFlow<UiState<AiSearchResult?>>(UiState.Success(null))
    val aiSearchState: StateFlow<UiState<AiSearchResult?>> = _aiSearchState.asStateFlow()

    private val _dailyMixState = MutableStateFlow<UiState<AiPlaylistResult?>>(UiState.Success(null))
    val dailyMixState: StateFlow<UiState<AiPlaylistResult?>> = _dailyMixState.asStateFlow()

    private val _songStoryState = MutableStateFlow<UiState<String>>(UiState.Success(""))
    val songStoryState: StateFlow<UiState<String>> = _songStoryState.asStateFlow()

    private val _storySongId = MutableStateFlow<String?>(null)
    val storySongId: StateFlow<String?> = _storySongId.asStateFlow()

    init {
        restoreResumeAndRecentState()
        restoreCachedMegaPlaylists()
        startResumeStateAutoSaveLoop()
        observeAdminLockEnforcement()
        adminControlStorage.touchCurrentUserActive()
        refreshCatalog(showToastOnSuccess = false)
    }

    private fun observeAdminLockEnforcement() {
        viewModelScope.launch {
            adminControlState.collect { ctrl ->
                if (ctrl.isCurrentUserBlocked) {
                    saveResumeStateNow(syncCommit = true)
                    audioPlayer.forceStopForLock()
                }
            }
        }
    }

    fun stopPlaybackForLock() {
        saveResumeStateNow(syncCommit = true)
        audioPlayer.forceStopForLock()
    }

    fun signUpUserAccount(name: String, password: String): UserAuthOutcome {
        val outcome = adminControlStorage.signUpUser(name, password)
        if (outcome is UserAuthOutcome.Success) {
            viewModelScope.launch {
                repository.updateUserLists(currentUserId, displayName = outcome.user.name)
            }
            _toastMessage.value = outcome.message
        }
        return outcome
    }

    fun loginUserAccount(name: String, password: String): UserAuthOutcome {
        val outcome = adminControlStorage.loginUser(name, password)
        if (outcome is UserAuthOutcome.Success) {
            viewModelScope.launch {
                repository.updateUserLists(currentUserId, displayName = outcome.user.name)
            }
        }
        return outcome
    }

    fun logoutUserAccount() {
        saveResumeStateNow(syncCommit = true)
        audioPlayer.forceStopForLock()
        adminControlStorage.logoutUser()
    }

    fun revealUserPasswordForAdmin(record: ManagedUserRecord): String =
        adminControlStorage.revealUserPasswordForAdmin(record)

    fun verifyAdminLogin(username: String, password: String): Boolean =
        adminControlStorage.verifyAdminLogin(username, password)

    fun lockManagedUser(userId: String) {
        adminControlStorage.lockUser(userId)
        if (adminControlState.value.loggedInUserId == userId) {
            stopPlaybackForLock()
        }
        _toastMessage.value = "User locked immediately"
    }

    fun unlockManagedUser(userId: String) {
        adminControlStorage.unlockUser(userId)
        _toastMessage.value = "User unlocked"
    }

    fun setAppLocked(locked: Boolean) {
        adminControlStorage.setAppLocked(locked)
        if (locked) {
            stopPlaybackForLock()
        }
        _toastMessage.value = if (locked) "App Lock ON — all users locked" else "App Lock OFF — normal access restored"
    }

    fun setBroadcastMessage(message: String) {
        adminControlStorage.setBroadcastMessage(message)
        _toastMessage.value = if (message.isBlank()) "Broadcast cleared" else "Broadcast sent to all users"
    }

    fun changeAdminPassword(oldPassword: String, newPassword: String): Result<Unit> {
        val res = adminControlStorage.changeAdminPassword(oldPassword, newPassword)
        res.onSuccess { _toastMessage.value = "Admin password updated" }
        return res
    }

    private fun restoreResumeAndRecentState() {
        val savedResume = resumeStorage.loadResumeState()
        if (savedResume != null) {
            _resumeState.value = savedResume
            if (savedResume.lastPlaylistId.isNotBlank()) {
                _activeMegaPlaylistId.value = savedResume.lastPlaylistId
            }
            if (savedResume.lastPlaylistName.isNotBlank()) {
                _activePlaylistName.value = savedResume.lastPlaylistName
            }
        }
        _recentlyPlayedSongs.value = resumeStorage.loadRecentlyPlayed()
    }

    /**
     * Saves playback resume_state to persistent local storage every 2 seconds while playing,
     * ensuring the user never loses their exact song, timestamp, playlist, or queue position.
     */
    private fun startResumeStateAutoSaveLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(2000L)
                val pState = playerState.value
                if (pState.currentSong != null && (pState.playing || pState.positionMs > 0L)) {
                    saveResumeStateNow(syncCommit = false)
                }
            }
        }
    }

    fun onAppBackgrounded() {
        saveResumeStateNow(syncCommit = true)
        adminControlStorage.markCurrentUserOffline()
    }

    fun onAppForegrounded() {
        adminControlStorage.touchCurrentUserActive()
        if (adminControlState.value.isCurrentUserBlocked) {
            audioPlayer.forceStopForLock()
        }
    }

    fun saveResumeStateNow(syncCommit: Boolean = false) {
        val pState = playerState.value
        val currentSong = pState.currentSong ?: return
        val queue = pState.queue.ifEmpty { listOf(currentSong) }
        val idx = queue.indexOfFirst { it.id == currentSong.id }
            .takeIf { it >= 0 }
            ?: pState.currentIndex.coerceIn(0, queue.lastIndex)

        val playlistId = _activeMegaPlaylistId.value.orEmpty()
        val playlistName = _activePlaylistName.value.ifBlank {
            AmazonPlaylistsCatalog.findSpecById(playlistId)?.title
                ?: currentSong.albumName.ifBlank { "Now Playing" }
        }
        val durationSec = maxOf(pState.durationMs / 1000L, currentSong.durationSec).coerceAtLeast(1L)
        val currentSec = (pState.positionMs / 1000L).coerceIn(0L, durationSec)

        val snapshot = ResumePlaybackState(
            lastSongId = currentSong.id,
            lastSongTitle = currentSong.title,
            lastSongArtist = currentSong.artistName,
            lastSongCoverUrl = currentSong.coverUrl,
            lastPlaylistId = playlistId,
            lastPlaylistName = playlistName,
            currentTimeSec = currentSec,
            durationSec = durationSec,
            isPlaying = pState.playing,
            currentIndex = idx,
            queue = queue,
            savedAtMs = System.currentTimeMillis()
        )
        _resumeState.value = snapshot
        resumeStorage.saveResumeState(snapshot, syncCommit = syncCommit)
    }

    /**
     * Resumes the exact saved song from the exact saved second, in the exact saved playlist & queue position.
     */
    fun resumeFromSavedState() {
        val saved = _resumeState.value ?: resumeStorage.loadResumeState() ?: return
        val restoredQueue = saved.queue.ifEmpty { allSongs.value }
        val targetSong = restoredQueue.find { it.id == saved.lastSongId }
            ?: allSongs.value.find { it.id == saved.lastSongId }
            ?: restoredQueue.firstOrNull()
            ?: return

        val finalQueue = if (restoredQueue.any { it.id == targetSong.id }) {
            restoredQueue
        } else {
            listOf(targetSong) + restoredQueue
        }

        _activeMegaPlaylistId.value = saved.lastPlaylistId.ifBlank { null }
        _activePlaylistName.value = saved.lastPlaylistName.ifBlank {
            AmazonPlaylistsCatalog.findSpecById(saved.lastPlaylistId)?.title ?: targetSong.albumName
        }

        val startMs = (saved.currentTimeSec * 1000L).coerceAtLeast(0L)
        playSongInternal(
            song = targetSong,
            queue = finalQueue,
            keepActiveMegaPlaylist = true,
            startPositionMs = startMs,
            playlistNameOverride = _activePlaylistName.value
        )
    }

    fun playRecentlyPlayedSong(song: Song) {
        val saved = _resumeState.value
        val recentQueue = _recentlyPlayedSongs.value.ifEmpty { listOf(song) }
        val isExactResumeTrack = saved != null && saved.lastSongId == song.id && saved.currentTimeSec > 0L
        if (isExactResumeTrack) {
            resumeFromSavedState()
        } else {
            _activeMegaPlaylistId.value = null
            _activePlaylistName.value = "Recently Played"
            playSongInternal(
                song = song,
                queue = recentQueue,
                keepActiveMegaPlaylist = false,
                startPositionMs = 0L,
                playlistNameOverride = "Recently Played"
            )
        }
    }

    fun play2026Delivered() {
        val deliveredId = AmazonPlaylistsCatalog.YOUR_2026_DELIVERED.id
        val mostPlayed = buildUserMostPlayedSongs()
        val existingDelivered = _megaPlaylists.value[deliveredId]?.songs.orEmpty()
        val combined = (mostPlayed + existingDelivered + allSongs.value).distinctBy { it.id }

        if (combined.isEmpty()) {
            ensureMegaPlaylistLoaded(deliveredId)
            _toastMessage.value = "Loading Your 2026 Delivered..."
            return
        }

        // Update the 2026 Delivered playlist with user's most played songs right at the top
        _megaPlaylists.update { map ->
            val st = map[deliveredId] ?: MegaPlaylistState(spec = AmazonPlaylistsCatalog.YOUR_2026_DELIVERED)
            map + (deliveredId to st.copy(songs = combined, isLoading = false))
        }
        _activeMegaPlaylistId.value = deliveredId
        _activePlaylistName.value = AmazonPlaylistsCatalog.YOUR_2026_DELIVERED.title
        audioPlayer.setShuffleEnabled(false)
        playSongInternal(
            song = combined.first(),
            queue = combined,
            keepActiveMegaPlaylist = true,
            startPositionMs = 0L,
            playlistNameOverride = AmazonPlaylistsCatalog.YOUR_2026_DELIVERED.title
        )
    }

    private fun buildUserMostPlayedSongs(): List<Song> {
        val bumps = localPlayBump.value
        val recent = _recentlyPlayedSongs.value
        val profile = currentProfile()
        val likedSet = profile.likedSongIds.toSet()
        val pool = (recent + cachedRoomSongs.value + allSongs.value).distinctBy { it.id }
        val scored = pool.filter { s ->
            (bumps[s.id] ?: 0L) > 0L || recent.any { it.id == s.id } || s.id in likedSet
        }.sortedByDescending { s ->
            val localCount = (bumps[s.id] ?: 0L) * 100L
            val recentRank = recent.indexOfFirst { it.id == s.id }.let { if (it >= 0) (20 - it) * 10L else 0L }
            val likedBonus = if (s.id in likedSet) 50L else 0L
            localCount + recentRank + likedBonus
        }
        return scored
    }

    private fun restoreCachedMegaPlaylists() {
        val restored = allCatalogSpecs.associate { spec ->
            val cached = megaCache.loadPlaylist(spec.id)
            spec.id to if (cached != null && cached.songs.isNotEmpty()) {
                MegaPlaylistState(
                    spec = spec,
                    songs = prioritizePersonalizedSongs(spec.id, cached.songs),
                    currentPage = 1,
                    nextCursorIndex = cached.nextCursorIndex,
                    isLoading = false,
                    hasMore = true
                )
            } else {
                MegaPlaylistState(spec = spec, isLoading = true)
            }
        }
        _megaPlaylists.value = restored
    }

    private fun prioritizePersonalizedSongs(playlistId: String, fetched: List<Song>): List<Song> {
        if (playlistId !in AmazonPlaylistsCatalog.PERSONALIZED_IDS) return fetched
        val userTop = buildUserMostPlayedSongs()
        return if (userTop.isEmpty()) fetched else (userTop + fetched).distinctBy { it.id }
    }

    fun refreshCatalog(showToastOnSuccess: Boolean = true) {
        viewModelScope.launch {
            _catalogLoading.value = true
            _catalogError.value = null

            // Load unified All Playlists & curated playlists with bounded concurrency (50 songs per page)
            MegaPlaylistsCatalog.ALL.forEach { spec ->
                launch {
                    playlistFetchSemaphore.withPermit {
                        loadInitialMegaPlaylist(spec, forceRefresh = showToastOnSuccess, targetBatchSize = 50)
                    }
                }
            }
            AmazonPlaylistsCatalog.UNIQUE_SPECS.forEach { spec ->
                launch {
                    playlistFetchSemaphore.withPermit {
                        loadInitialMegaPlaylist(spec, forceRefresh = showToastOnSuccess, targetBatchSize = 50)
                    }
                }
            }

            var loadedFeed: com.example.network.SaavnHomeFeed? = null
            for (attempt in 1..3) {
                Log.d(TAG, "Auto-fetching full Saavn songs (attempt $attempt/3)")
                val res = SaavnApiClient.fetchHomeFeed()
                val feed = res.getOrNull()
                if (feed != null && (feed.trendingTelugu.isNotEmpty() || feed.hindiHits.isNotEmpty())) {
                    loadedFeed = feed
                    break
                }
                if (attempt < 3) {
                    delay(650L)
                }
            }
            if (loadedFeed != null) {
                _trendingTeluguSongs.value = loadedFeed.trendingTelugu
                _newReleaseAlbums.value = loadedFeed.newReleases
                _hindiHitsSongs.value = loadedFeed.hindiHits
                _topArtists.value = loadedFeed.topArtists
                if (showToastOnSuccess) {
                    _toastMessage.value = "Updated all playlists from Saavn (320kbps)"
                }
            } else {
                val cachedSaavn = cachedRoomSongs.value.filter { it.createdBy == "saavn" && it.durationSec > 120L }
                if (cachedSaavn.isNotEmpty() && _trendingTeluguSongs.value.isEmpty()) {
                    _trendingTeluguSongs.value = cachedSaavn.filter { it.language.equals("Telugu", true) }.ifEmpty { cachedSaavn }
                    _hindiHitsSongs.value = cachedSaavn.filter { it.language.equals("Hindi", true) }
                }
            }
            _catalogLoading.value = false
            _catalogError.value = null
        }
    }

    private suspend fun loadInitialMegaPlaylist(
        spec: MegaPlaylistSpec,
        forceRefresh: Boolean = false,
        targetBatchSize: Int = 50
    ) {
        val current = _megaPlaylists.value[spec.id] ?: MegaPlaylistState(spec = spec)
        if (!forceRefresh && current.songs.size >= 50 && current.currentPage >= 1) {
            return
        }
        _megaPlaylists.update { map ->
            val st = map[spec.id] ?: MegaPlaylistState(spec = spec)
            map + (spec.id to st.copy(isLoading = st.songs.isEmpty()))
        }

        val existingIds = current.songs.mapTo(HashSet()) { it.id }
        var batchResult: SaavnApiClient.MegaPlaylistBatch? = null
        for (attempt in 1..3) {
            val res = SaavnApiClient.fetchMegaPlaylistBatch(
                spec = spec,
                startCursorIndex = if (forceRefresh) 0 else current.nextCursorIndex,
                existingIds = if (forceRefresh) emptySet() else existingIds,
                targetBatchSize = targetBatchSize
            )
            val data = res.getOrNull()
            if (data != null && data.newSongs.isNotEmpty()) {
                batchResult = data
                break
            }
            if (attempt < 3) delay(500L)
        }

        if (batchResult != null) {
            val rawMerged = if (forceRefresh) {
                (batchResult.newSongs + current.songs).distinctBy { it.id }
            } else {
                (current.songs + batchResult.newSongs).distinctBy { it.id }
            }
            val merged = prioritizePersonalizedSongs(spec.id, rawMerged)
            megaCache.savePlaylist(spec.id, merged, batchResult.nextCursorIndex)
            _megaPlaylists.update { map ->
                val st = map[spec.id] ?: MegaPlaylistState(spec = spec)
                map + (spec.id to st.copy(
                    songs = merged,
                    currentPage = maxOf(st.currentPage, 1),
                    nextCursorIndex = batchResult.nextCursorIndex,
                    isLoading = false,
                    hasMore = batchResult.hasMore
                ))
            }
            if (_activeMegaPlaylistId.value == spec.id) {
                audioPlayer.appendQueueSongs(merged)
            }
        } else {
            _megaPlaylists.update { map ->
                val st = map[spec.id] ?: MegaPlaylistState(spec = spec)
                map + (spec.id to st.copy(isLoading = false))
            }
        }
    }

    fun ensureMegaPlaylistLoaded(playlistId: String) {
        val spec = AmazonPlaylistsCatalog.findSpecById(playlistId) ?: return
        val st = _megaPlaylists.value[playlistId]
        if (st == null || st.songs.size < 50) {
            viewModelScope.launch {
                loadInitialMegaPlaylist(spec, forceRefresh = false, targetBatchSize = 50)
            }
        }
    }

    fun loadMoreMegaPlaylist(playlistId: String) {
        val spec = AmazonPlaylistsCatalog.findSpecById(playlistId) ?: return
        val st = _megaPlaylists.value[playlistId] ?: return
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return

        _megaPlaylists.update { map ->
            val current = map[playlistId] ?: return@update map
            map + (playlistId to current.copy(isLoadingMore = true))
        }

        viewModelScope.launch {
            val latest = _megaPlaylists.value[playlistId] ?: return@launch
            val existingIds = latest.songs.mapTo(HashSet()) { it.id }
            val res = SaavnApiClient.fetchMegaPlaylistBatch(
                spec = spec,
                startCursorIndex = latest.nextCursorIndex,
                existingIds = existingIds,
                targetBatchSize = 20
            )
            val batch = res.getOrNull()
            if (batch != null) {
                val merged = (latest.songs + batch.newSongs).distinctBy { it.id }
                megaCache.savePlaylist(playlistId, merged, batch.nextCursorIndex)
                _megaPlaylists.update { map ->
                    val cur = map[playlistId] ?: return@update map
                    map + (playlistId to cur.copy(
                        songs = merged,
                        currentPage = cur.currentPage + 1,
                        nextCursorIndex = batch.nextCursorIndex,
                        isLoadingMore = false,
                        hasMore = batch.hasMore
                    ))
                }
                if (_activeMegaPlaylistId.value == playlistId && batch.newSongs.isNotEmpty()) {
                    audioPlayer.appendQueueSongs(batch.newSongs)
                }
            } else {
                _megaPlaylists.update { map ->
                    val cur = map[playlistId] ?: return@update map
                    map + (playlistId to cur.copy(isLoadingMore = false))
                }
            }
        }
    }

    fun searchLiveSaavn(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _liveSearchSongs.value = emptyList()
            _liveSearchError.value = null
            _liveSearchLoading.value = false
            return
        }
        viewModelScope.launch {
            _liveSearchLoading.value = true
            _liveSearchError.value = null
            var results: List<Song> = emptyList()
            for (attempt in 1..3) {
                val res = SaavnApiClient.searchSongs(clean, limit = 30)
                val list = res.getOrNull().orEmpty().filter { it.durationSec > 120L }
                if (list.isNotEmpty()) {
                    results = list
                    break
                }
                if (attempt < 3) delay(500L)
            }
            _liveSearchSongs.value = results
            _liveSearchLoading.value = false
            _liveSearchError.value = null
        }
    }

    fun loadAlbumSongs(album: Album) {
        viewModelScope.launch {
            _detailLoading.value = true
            _detailSongs.value = emptyList()
            val res = SaavnApiClient.fetchAlbumSongs(album.id, album.title)
            _detailLoading.value = false
            res.onSuccess { _detailSongs.value = it }
                .onFailure { _toastMessage.value = "Could not load album tracks" }
        }
    }

    fun loadArtistSongs(artistId: String, artistName: String) {
        viewModelScope.launch {
            _detailLoading.value = true
            _detailSongs.value = emptyList()
            val res = SaavnApiClient.fetchArtistSongs(artistId, artistName)
            _detailLoading.value = false
            res.onSuccess { _detailSongs.value = it }
                .onFailure { _toastMessage.value = "Could not load artist tracks" }
        }
    }

    fun currentProfile(): UserProfile {
        return (userProfileState.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            username = username,
            displayName = userDisplayName,
            isAdmin = isAdmin
        )
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun updateUsername(newDisplayName: String) {
        val trimmed = newDisplayName.trim()
        if (trimmed.isBlank()) {
            _toastMessage.value = "Display name cannot be empty"
            return
        }
        viewModelScope.launch {
            val res = repository.updateUserLists(currentUserId, displayName = trimmed)
            adminControlStorage.updateCurrentUserDisplayName(trimmed)
            res.onSuccess { _toastMessage.value = "Profile name updated to \"$trimmed\"" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update name" }
        }
    }

    fun playMegaPlaylist(playlistId: String, startSong: Song? = null, shuffle: Boolean = false) {
        val spec = AmazonPlaylistsCatalog.findSpecById(playlistId)
        val songs = _megaPlaylists.value[playlistId]?.songs.orEmpty()
        if (songs.isEmpty()) {
            ensureMegaPlaylistLoaded(playlistId)
            return
        }

        // If user taps Play on the SAME playlist currently saved in resume_state (and didn't pick a different song or shuffle),
        // resume from where they left off instead of restarting from song #1!
        val saved = _resumeState.value
        if (startSong == null && !shuffle && saved != null && saved.lastPlaylistId == playlistId && playerState.value.currentSong == null) {
            resumeFromSavedState()
            return
        }

        _activeMegaPlaylistId.value = playlistId
        _activePlaylistName.value = spec?.title ?: playlistId
        audioPlayer.setShuffleEnabled(shuffle)
        val initialSong = startSong ?: if (shuffle) songs[Random.nextInt(songs.size)] else songs.first()
        playSongInternal(
            song = initialSong,
            queue = songs,
            keepActiveMegaPlaylist = true,
            startPositionMs = 0L,
            playlistNameOverride = _activePlaylistName.value
        )
    }

    fun playSong(song: Song, queue: List<Song> = allSongs.value, playlistName: String = "") {
        playSongInternal(
            song = song,
            queue = queue,
            keepActiveMegaPlaylist = false,
            startPositionMs = 0L,
            playlistNameOverride = playlistName.ifBlank { song.albumName.ifBlank { "Now Playing" } }
        )
    }

    private fun playSongInternal(
        song: Song,
        queue: List<Song>,
        keepActiveMegaPlaylist: Boolean,
        startPositionMs: Long = 0L,
        playlistNameOverride: String = ""
    ) {
        if (adminControlState.value.isCurrentUserBlocked) {
            audioPlayer.forceStopForLock()
            return
        }
        consecutivePlaybackErrors = 0
        if (!keepActiveMegaPlaylist) {
            _activeMegaPlaylistId.value = null
        }
        if (playlistNameOverride.isNotBlank()) {
            _activePlaylistName.value = playlistNameOverride
        }
        val effectiveQueue = queue.ifEmpty { allSongs.value.ifEmpty { listOf(song) } }
        if (song.createdBy == "saavn" && !song.audioUrl.contains("_320")) {
            audioPlayer.playSong(song, effectiveQueue, startPositionMs = startPositionMs)
            recordPlaybackTelemetry(song)
            saveResumeStateNow(syncCommit = false)
            viewModelScope.launch {
                val upgraded = SaavnApiClient.fetchSongDetailsById(song.id)
                if (upgraded != null && upgraded.audioUrl.isNotBlank() && upgraded.audioUrl != song.audioUrl) {
                    val upgradedQueue = effectiveQueue.map { if (it.id == upgraded.id) upgraded else it }
                    if (playerState.value.currentSong?.id == upgraded.id) {
                        val preservedPos = maxOf(playerState.value.positionMs, startPositionMs)
                        audioPlayer.playSong(upgraded, upgradedQueue, startPositionMs = preservedPos)
                        saveResumeStateNow(syncCommit = false)
                    }
                    repository.cacheSong(upgraded)
                }
            }
        } else {
            audioPlayer.playSong(song, effectiveQueue, startPositionMs = startPositionMs)
            recordPlaybackTelemetry(song)
            saveResumeStateNow(syncCommit = false)
        }
    }

    fun togglePlayPause() {
        if (adminControlState.value.isCurrentUserBlocked) {
            audioPlayer.forceStopForLock()
            return
        }
        if (playerState.value.currentSong == null) {
            if (_resumeState.value != null) {
                resumeFromSavedState()
            } else {
                allSongs.value.firstOrNull()?.let { playSong(it, allSongs.value) }
            }
        } else {
            audioPlayer.togglePlayPause()
            saveResumeStateNow(syncCommit = false)
        }
    }

    fun seekTo(ms: Long, isLiveScrub: Boolean = false) = audioPlayer.seekTo(ms, notifyCompleted = !isLiveScrub)
    fun setVolume(vol: Float) = audioPlayer.setVolume(vol)
    fun toggleShuffle() = audioPlayer.toggleShuffle()
    fun cycleRepeatMode() = audioPlayer.cycleRepeatMode()
    fun toggleEnhance() = audioPlayer.toggleEnhance()
    fun selectSoundMode(mode: SoundMode) = audioPlayer.selectSoundMode(mode)
    fun selectEqPreset(preset: EqPreset) = audioPlayer.selectEqPreset(preset)
    fun setEqBand(index: Int, gainDb: Float) = audioPlayer.setEqBand(index, gainDb)
    fun updateEnhancerSettings(transform: (AudioEnhancerSettings) -> AudioEnhancerSettings) =
        audioPlayer.updateEnhancer(transform)
    fun addToQueue(song: Song) {
        audioPlayer.addToQueue(song)
        viewModelScope.launch { repository.cacheSong(song) }
        _toastMessage.value = "Added \"${song.title}\" to queue"
    }

    fun playNext(fromUserSkip: Boolean = true): Boolean {
        if (adminControlState.value.isCurrentUserBlocked) {
            audioPlayer.forceStopForLock()
            return false
        }
        val state = playerState.value
        val activeMegaId = _activeMegaPlaylistId.value
        if (activeMegaId != null && state.currentIndex >= state.queue.size - 5) {
            loadMoreMegaPlaylist(activeMegaId)
        }

        val queue = state.queue.ifEmpty { allSongs.value }
        if (queue.isEmpty()) return false

        val nextIndex = if (state.shuffleEnabled && queue.size > 1) {
            val candidates = queue.indices.filter { it != state.currentIndex }
            candidates[Random.nextInt(candidates.size)]
        } else if (state.currentIndex + 1 < queue.size) {
            state.currentIndex + 1
        } else {
            0
        }

        val nextSong = queue[nextIndex]
        audioPlayer.playSong(nextSong, queue, startPositionMs = 0L)
        recordPlaybackTelemetry(nextSong)
        saveResumeStateNow(syncCommit = false)
        return true
    }

    fun playPrevious(): Boolean {
        val state = playerState.value
        val queue = state.queue.ifEmpty { allSongs.value }
        if (queue.isEmpty()) return false

        if (state.positionMs > 4000L) {
            audioPlayer.seekTo(0L)
            return true
        }

        val prevIndex = if (state.currentIndex - 1 >= 0) state.currentIndex - 1 else queue.lastIndex
        val prevSong = queue[prevIndex]
        audioPlayer.playSong(prevSong, queue, startPositionMs = 0L)
        recordPlaybackTelemetry(prevSong)
        saveResumeStateNow(syncCommit = false)
        return true
    }

    private fun handleTrackEnded() {
        val state = playerState.value
        val queue = state.queue
        if (queue.isEmpty()) return
        val activeMegaId = _activeMegaPlaylistId.value
        if (activeMegaId != null) {
            // Endless playlist: preload next 35+ if near end and ALWAYS auto-advance, never stop
            if (state.currentIndex >= queue.size - 5) {
                loadMoreMegaPlaylist(activeMegaId)
            }
            playNext(fromUserSkip = false)
        } else if (state.repeatMode == RepeatMode.ALL || state.currentIndex + 1 < queue.size || state.shuffleEnabled) {
            playNext(fromUserSkip = false)
        }
    }

    /**
     * Silent auto-skip when a track stream fails: waits 1 second, never shows an error popup or freezes.
     * Guards against infinite loops by capping consecutive failures at 5.
     */
    private fun handleTrackErrorSilently() {
        consecutivePlaybackErrors += 1
        val failedSongId = playerState.value.currentSong?.id
        val queue = playerState.value.queue
        if (queue.size <= 1 || consecutivePlaybackErrors > 5) {
            Log.w(TAG, "Stopping silent auto-skip after $consecutivePlaybackErrors consecutive errors")
            return
        }
        viewModelScope.launch {
            delay(1000L)
            val current = playerState.value
            if (current.currentSong?.id == failedSongId && !current.playing) {
                playNext(fromUserSkip = false)
            }
        }
    }

    private fun recordPlaybackTelemetry(song: Song) {
        adminControlStorage.recordSongPlayed()
        localPlayBump.value = localPlayBump.value.toMutableMap().apply {
            this[song.id] = (this[song.id] ?: 0L) + 1L
        }
        // Persist last 10 full Song objects immediately for Home "Recently Played" row
        val updatedRecentSongs = (listOf(song) + _recentlyPlayedSongs.value.filter { it.id != song.id })
            .take(ResumeStateStorage.MAX_RECENTLY_PLAYED)
        _recentlyPlayedSongs.value = updatedRecentSongs
        resumeStorage.saveRecentlyPlayed(updatedRecentSongs)

        viewModelScope.launch {
            repository.cacheSong(song)
            val profile = currentProfile()
            val updatedRecent = (listOf(song.id) + profile.recentlyPlayedIds.filter { it != song.id }).take(50)
            repository.updateUserLists(
                userId = currentUserId,
                recentlyPlayedIds = updatedRecent
            )
            repository.incrementSongPlayCount(song.id)
        }
    }

    fun toggleLikeSong(songId: String) {
        viewModelScope.launch {
            allSongs.value.find { it.id == songId }?.let { repository.cacheSong(it) }
            val profile = currentProfile()
            val updated = if (songId in profile.likedSongIds) {
                profile.likedSongIds - songId
            } else {
                (listOf(songId) + profile.likedSongIds).take(200)
            }
            val result = repository.updateUserLists(currentUserId, likedSongIds = updated)
            result.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update likes" }
        }
    }

    fun toggleFollowArtist(artistId: String) {
        viewModelScope.launch {
            val profile = currentProfile()
            val updated = if (artistId in profile.followedArtistIds) {
                profile.followedArtistIds - artistId
            } else {
                (listOf(artistId) + profile.followedArtistIds).take(50)
            }
            val result = repository.updateUserLists(currentUserId, followedArtistIds = updated)
            result.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to update follow status" }
        }
    }

    fun toggleDownloadSong(song: Song) {
        val profile = currentProfile()
        viewModelScope.launch {
            repository.cacheSong(song)
            val alreadyDownloaded = song.id in profile.downloadedSongIds
            val dir = File(appContext.filesDir, "downloads").apply { mkdirs() }
            val dest = File(dir, "${song.id}.m4a")
            if (alreadyDownloaded) {
                dest.delete()
            } else if (song.audioUrl.startsWith("http")) {
                _toastMessage.value = "Downloading \"${song.title}\"..."
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val req = Request.Builder().url(song.audioUrl).build()
                        OkHttpClient().newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                resp.body?.byteStream()?.use { input ->
                                    dest.outputStream().use { out -> input.copyTo(out) }
                                }
                                dest.length() > 1024L
                            } else false
                        }
                    } catch (_: Exception) {
                        false
                    }
                }
                if (!ok) {
                    dest.delete()
                    _toastMessage.value = "Download failed for \"${song.title}\""
                    return@launch
                }
            }
            val updated = if (alreadyDownloaded) {
                profile.downloadedSongIds - song.id
            } else {
                (listOf(song.id) + profile.downloadedSongIds).take(200)
            }
            val result = repository.updateUserLists(currentUserId, downloadedSongIds = updated)
            result.onSuccess {
                _toastMessage.value = if (alreadyDownloaded) "Removed from Downloads" else "Downloaded \"${song.title}\" for offline play"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Download update failed"
            }
        }
    }

    fun createPlaylist(title: String, description: String, songIds: List<String> = emptyList()) {
        viewModelScope.launch {
            songIds.forEach { id -> allSongs.value.find { it.id == id }?.let { repository.cacheSong(it) } }
            val firstCover = songIds.firstOrNull()?.let { id -> allSongs.value.find { it.id == id }?.coverUrl }
                ?: "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&w=600&q=80"
            val result = repository.createPlaylist(
                userId = currentUserId,
                title = title,
                description = description,
                coverUrl = firstCover,
                songIds = songIds,
                aiGenerated = false
            )
            result.onSuccess { _toastMessage.value = "Playlist \"$title\" created" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Could not create playlist" }
        }
    }

    fun updatePlaylist(playlist: Playlist, newTitle: String, newDesc: String, newSongIds: List<String>) {
        viewModelScope.launch {
            newSongIds.forEach { id -> allSongs.value.find { it.id == id }?.let { repository.cacheSong(it) } }
            val result = repository.updatePlaylist(currentUserId, playlist.id, newTitle, newDesc, newSongIds)
            result.onSuccess { _toastMessage.value = "Playlist updated" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun addSongToPlaylist(playlist: Playlist, song: Song) {
        if (song.id in playlist.songIds) {
            _toastMessage.value = "Already in \"${playlist.title}\""
            return
        }
        viewModelScope.launch { repository.cacheSong(song) }
        updatePlaylist(playlist, playlist.title, playlist.description, playlist.songIds + song.id)
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            val result = repository.deletePlaylist(currentUserId, playlistId)
            result.onSuccess { _toastMessage.value = "Playlist deleted" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }


    fun submitReport(song: Song, reason: String) {
        viewModelScope.launch {
            val result = repository.submitReport(currentUserId, song.id, song.title, reason)
            result.onSuccess { _toastMessage.value = "Report submitted to moderators" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to submit report" }
        }
    }

    fun resolveReport(reportId: String) {
        viewModelScope.launch {
            val result = repository.resolveReport(reportId)
            result.onSuccess { _toastMessage.value = "Report marked resolved" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to resolve report" }
        }
    }

    fun publishAdminSong(
        title: String,
        artistName: String,
        albumName: String,
        language: String,
        genre: String,
        mood: String,
        releaseYear: Long,
        durationSec: Long,
        coverUrl: String,
        audioUrl: String,
        aiStory: String?
    ) {
        viewModelScope.launch {
            val result = repository.publishAdminSong(
                userId = currentUserId,
                title = title,
                artistName = artistName,
                albumName = albumName,
                language = language,
                genre = genre,
                mood = mood,
                releaseYear = releaseYear,
                durationSec = durationSec,
                coverUrl = coverUrl,
                audioUrl = audioUrl,
                aiStory = aiStory
            )
            result.onSuccess { _toastMessage.value = "Published \"$title\" to catalog!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Publish failed" }
        }
    }

    fun deleteAdminSong(songId: String) {
        viewModelScope.launch {
            val result = repository.deleteAdminSong(songId)
            result.onSuccess { _toastMessage.value = "Song removed from catalog" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    // ---- AI FEATURES (Firebase AI Logic / Gemini) ----

    fun loadAiSongStory(song: Song) {
        _storySongId.value = song.id
        _songStoryState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val story = aiRepository.streamSongStory(song) { partial ->
                    _songStoryState.value = UiState.Success(partial)
                }
                _songStoryState.value = UiState.Success(
                    story.ifBlank { song.aiStory.ifBlank { "A heartfelt composition by ${song.artistName}." } }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI song story timed out", e)
                _songStoryState.value = UiState.Error("AI story timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI song story failed", e)
                _songStoryState.value = UiState.Error(e.localizedMessage ?: "AI insight failed")
            }
        }
    }

    fun runAiDj(moodPrompt: String, autoPlay: Boolean = true) {
        _aiDjState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val catalog = allSongs.value
                if (catalog.isEmpty()) {
                    _aiDjState.value = UiState.Error("Songs are still loading from Saavn. Try again in a moment.")
                    return@launch
                }
                val profile = currentProfile()
                val recent = profile.recentlyPlayedIds.mapNotNull { id -> catalog.find { it.id == id } }
                val liked = profile.likedSongIds.mapNotNull { id -> catalog.find { it.id == id } }
                val res = aiRepository.runAiDj(moodPrompt, recent, liked, catalog)
                _aiDjState.value = UiState.Success(res)
                if (autoPlay) {
                    val queue = res.songIds.mapNotNull { id -> catalog.find { it.id == id } }
                    queue.firstOrNull()?.let { playSong(it, queue) }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI DJ timed out", e)
                _aiDjState.value = UiState.Error("AI DJ timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI DJ failed", e)
                _aiDjState.value = UiState.Error(e.localizedMessage ?: "AI DJ unavailable")
            }
        }
    }

    fun generateMoodPlaylist(moodPrompt: String) {
        _moodPlaylistState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val catalog = allSongs.value
                if (catalog.isEmpty()) {
                    _moodPlaylistState.value = UiState.Error("Load Saavn songs first using Refresh.")
                    return@launch
                }
                val res = aiRepository.generateMoodPlaylist(moodPrompt, catalog)
                _moodPlaylistState.value = UiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Mood playlist generation timed out", e)
                _moodPlaylistState.value = UiState.Error("Playlist generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Mood playlist generation failed", e)
                _moodPlaylistState.value = UiState.Error(e.localizedMessage ?: "Failed to generate playlist")
            }
        }
    }

    fun saveAiPlaylistToLibrary(result: AiPlaylistResult) {
        viewModelScope.launch {
            result.songIds.forEach { id -> allSongs.value.find { it.id == id }?.let { repository.cacheSong(it) } }
            val cover = result.songIds.firstOrNull()?.let { id -> allSongs.value.find { it.id == id }?.coverUrl }
                ?: "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?auto=format&fit=crop&w=600&q=80"
            val res = repository.createPlaylist(
                userId = currentUserId,
                title = result.title,
                description = result.description,
                coverUrl = cover,
                songIds = result.songIds,
                aiGenerated = true,
                moodTag = result.moodTag
            )
            res.onSuccess { _toastMessage.value = "Saved \"${result.title}\" to Your Library" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save playlist" }
        }
    }

    fun runAiSearch(query: String) {
        if (query.isBlank()) return
        _aiSearchState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val live = SaavnApiClient.searchSongs(query, limit = 20).getOrDefault(emptyList())
                if (live.isNotEmpty()) {
                    _liveSearchSongs.value = live
                }
                val catalog = (live + allSongs.value).distinctBy { it.id }
                val res = aiRepository.aiIntentSearch(query, catalog)
                _aiSearchState.value = UiState.Success(res)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI search timed out", e)
                _aiSearchState.value = UiState.Error("AI search timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI search failed", e)
                _aiSearchState.value = UiState.Error(e.localizedMessage ?: "AI search failed")
            }
        }
    }

    fun clearAiSearch() {
        _aiSearchState.value = UiState.Success(null)
    }

    fun generateDailyMix() {
        _dailyMixState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val catalog = allSongs.value
                if (catalog.isEmpty()) {
                    _dailyMixState.value = UiState.Error("Load Saavn songs first using Refresh.")
                    return@launch
                }
                val profile = currentProfile()
                val recent = profile.recentlyPlayedIds.mapNotNull { id -> catalog.find { it.id == id } }
                val liked = profile.likedSongIds.mapNotNull { id -> catalog.find { it.id == id } }
                val mix = aiRepository.generateDailyMix(recent, liked, catalog)
                _dailyMixState.value = UiState.Success(mix)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily mix timed out", e)
                _dailyMixState.value = UiState.Error("Daily Mix timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily mix failed", e)
                _dailyMixState.value = UiState.Error(e.localizedMessage ?: "Daily Mix failed")
            }
        }
    }

    override fun onCleared() {
        saveResumeStateNow(syncCommit = true)
        super.onCleared()
        audioPlayer.release()
    }
}
