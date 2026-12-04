package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.model.AudioEnhancerSettings
import com.example.model.EqPreset
import com.example.model.PlayerUiState
import com.example.model.RepeatMode
import com.example.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private const val TAG = "TuneAudioPlayer"
private const val MIN_VALID_CACHE_BYTES = 16_384L
private const val MAX_CACHE_FILES = 28

class TuneAudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var mediaPlayer: MediaPlayer? = null
    private var preloadedPlayer: MediaPlayer? = null
    private var preloadedSongId: String? = null
    @Volatile
    private var preloadedReady: Boolean = false

    private var progressJob: Job? = null
    private var loadJob: Job? = null
    private var preloadJob: Job? = null
    private val activeCacheJobs = ConcurrentHashMap<String, Job>()
    private val enhancerEngine = AudioEnhancerEngine()

    private val cacheDir: File by lazy {
        File(context.applicationContext.cacheDir, "r4_audio_cache").apply { mkdirs() }
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    var onTrackEnded: (() -> Unit)? = null
    var onTrackError: (() -> Unit)? = null
    var onTrackPrepared: (() -> Unit)? = null
    var onPlaybackPaused: ((PlayerUiState) -> Unit)? = null
    var onSeekCompleted: ((PlayerUiState) -> Unit)? = null

    fun playSong(
        song: Song,
        queue: List<Song> = emptyList(),
        startPositionMs: Long = 0L
    ) {
        val resolvedQueue = when {
            queue.isNotEmpty() -> queue
            _state.value.queue.any { it.id == song.id } -> _state.value.queue
            else -> listOf(song)
        }
        val idx = resolvedQueue.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
        val initialDurationMs = (song.durationSec * 1000L).coerceAtLeast(1000L)
        val safeStartMs = startPositionMs.coerceIn(0L, (initialDurationMs - 1000L).coerceAtLeast(0L))

        // Instant zero-gap handoff if next track was already pre-buffered in standby MediaPlayer
        if (safeStartMs == 0L && preloadedSongId == song.id && preloadedReady && preloadedPlayer != null) {
            val readyMp = preloadedPlayer!!
            preloadedPlayer = null
            preloadedSongId = null
            preloadedReady = false
            loadJob?.cancel()
            preloadJob?.cancel()

            releaseCurrentPlayerAsync()
            mediaPlayer = readyMp
            attachActiveListeners(readyMp, song, resolvedQueue, idx)

            val vol = _state.value.volume
            try {
                readyMp.setVolume(vol, vol)
                val reportedMs = readyMp.duration.toLong()
                val realDuration = if (reportedMs > 100_000L) reportedMs else maxOf(reportedMs, initialDurationMs)
                enhancerEngine.attachToSession(readyMp.audioSessionId, _state.value.enhancer)
                readyMp.start()
                _state.update {
                    it.copy(
                        currentSong = song,
                        queue = resolvedQueue,
                        currentIndex = idx,
                        buffering = false,
                        playing = true,
                        positionMs = 0L,
                        durationMs = realDuration,
                        errorMessage = null
                    )
                }
                onTrackPrepared?.invoke()
                startProgressTicker()
                cacheSongInBackground(song)
                prebufferUpcomingTrack(resolvedQueue, idx)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Instant preloaded handoff fallback for ${song.title}", e)
                releasePlayerSafelyAsync(readyMp)
                mediaPlayer = null
            }
        }

        // Optimistic UI update so tap feels instantaneous
        _state.update {
            it.copy(
                currentSong = song,
                queue = resolvedQueue,
                currentIndex = idx,
                buffering = true,
                playing = false,
                positionMs = safeStartMs,
                durationMs = initialDurationMs,
                errorMessage = null
            )
        }

        loadJob?.cancel()
        loadJob = scope.launch {
            val source = withContext(Dispatchers.IO) { resolvePlayableSource(song) }
            if (source.isBlank()) {
                _state.update { it.copy(buffering = false, playing = false, errorMessage = null) }
                onTrackError?.invoke()
                return@launch
            }
            startMediaPlayer(source, song, resolvedQueue, idx, safeStartMs)
            // Cache stream locally in background so replays & previous/next are instant
            if (source.startsWith("http")) {
                cacheSongInBackground(song)
            }
        }
    }

    private fun resolvePlayableSource(song: Song): String {
        val offlineFile = File(context.applicationContext.filesDir, "downloads/${song.id}.m4a")
        if (offlineFile.exists() && offlineFile.length() > MIN_VALID_CACHE_BYTES) {
            return offlineFile.absolutePath
        }
        val cachedFile = File(cacheDir, "${song.id}.m4a")
        if (cachedFile.exists() && cachedFile.length() > MIN_VALID_CACHE_BYTES) {
            // Touch file to keep it fresh in LRU cache
            cachedFile.setLastModified(System.currentTimeMillis())
            return cachedFile.absolutePath
        }
        return song.audioUrl.trim()
    }

    private suspend fun startMediaPlayer(
        source: String,
        song: Song,
        queue: List<Song>,
        idx: Int,
        startPositionMs: Long
    ) {
        releaseCurrentPlayerAsync()
        releasePreloadedPlayerAsync()

        val mp = MediaPlayer()
        mediaPlayer = mp

        mp.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build()
        )
        val vol = _state.value.volume
        mp.setVolume(vol, vol)

        mp.setOnPreparedListener { player ->
            if (mediaPlayer !== player) {
                releasePlayerSafelyAsync(player)
                return@setOnPreparedListener
            }
            val reportedMs = player.duration.toLong()
            val metadataMs = song.durationSec * 1000L
            val realDuration = if (reportedMs > 100_000L) reportedMs else maxOf(reportedMs, metadataMs)
            val resumeTargetMs = if (startPositionMs > 0L && realDuration > 2000L) {
                startPositionMs.coerceIn(0L, (realDuration - 1000L).coerceAtLeast(0L))
            } else {
                0L
            }
            if (resumeTargetMs > 0L) {
                try {
                    seekPlayerSmooth(player, resumeTargetMs)
                } catch (e: IllegalStateException) {
                    Log.w(TAG, "Initial resume seek failed", e)
                }
            }
            enhancerEngine.attachToSession(player.audioSessionId, _state.value.enhancer)
            player.start()
            _state.update {
                it.copy(
                    buffering = false,
                    playing = true,
                    durationMs = realDuration,
                    positionMs = resumeTargetMs,
                    errorMessage = null
                )
            }
            onTrackPrepared?.invoke()
            startProgressTicker()
            prebufferUpcomingTrack(queue, idx)
        }

        attachActiveListeners(mp, song, queue, idx)

        val preparedOk = withContext(Dispatchers.IO) {
            try {
                applyDataSource(mp, source)
                mp.prepareAsync()
                true
            } catch (e: Exception) {
                Log.w(TAG, "setDataSource failed for $source — auto-skipping silently", e)
                false
            }
        }
        if (!preparedOk && mediaPlayer === mp) {
            _state.update { it.copy(buffering = false, playing = false, errorMessage = null) }
            onTrackError?.invoke()
        }
    }

    private fun attachActiveListeners(
        mp: MediaPlayer,
        song: Song,
        queue: List<Song>,
        idx: Int
    ) {
        mp.setOnCompletionListener { player ->
            if (mediaPlayer !== player) return@setOnCompletionListener
            val mode = _state.value.repeatMode
            if (mode == RepeatMode.ONE) {
                try {
                    seekPlayerSmooth(player, 0L)
                    player.start()
                    _state.update { s -> s.copy(positionMs = 0L, playing = true) }
                } catch (_: IllegalStateException) {
                    onTrackEnded?.invoke()
                }
            } else {
                onTrackEnded?.invoke()
            }
        }

        mp.setOnErrorListener { player, what, extra ->
            if (mediaPlayer !== player) return@setOnErrorListener true
            Log.w(TAG, "MediaPlayer error what=$what extra=$extra for ${song.title} — auto-skipping silently")
            _state.update { it.copy(buffering = false, playing = false, errorMessage = null) }
            onTrackError?.invoke()
            true
        }
    }

    /**
     * Silently pre-buffers & pre-prepares the next song in queue so tapping Next or finishing a song
     * transitions with zero waiting gap.
     */
    private fun prebufferUpcomingTrack(queue: List<Song>, currentIndex: Int) {
        if (queue.size <= 1 || _state.value.shuffleEnabled) return
        val nextIndex = if (currentIndex + 1 < queue.size) currentIndex + 1 else 0
        val nextSong = queue.getOrNull(nextIndex) ?: return
        if (nextSong.id == preloadedSongId && preloadedPlayer != null) return

        preloadJob?.cancel()
        preloadJob = scope.launch(Dispatchers.IO) {
            // Brief yield so current track's audio stream gets full bandwidth first
            delay(600L)
            if (!isActive) return@launch

            val nextSource = resolvePlayableSource(nextSong)
            if (nextSource.isBlank()) return@launch

            // Also warm disk cache for the upcoming track
            if (nextSource.startsWith("http")) {
                cacheSongInBackground(nextSong)
            }

            releasePreloadedPlayerAsync()
            val standby = MediaPlayer()
            standby.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            standby.setOnPreparedListener { readyPlayer ->
                if (preloadedPlayer === readyPlayer) {
                    preloadedReady = true
                } else {
                    releasePlayerSafelyAsync(readyPlayer)
                }
            }
            standby.setOnErrorListener { failedPlayer, _, _ ->
                if (preloadedPlayer === failedPlayer) {
                    preloadedPlayer = null
                    preloadedSongId = null
                    preloadedReady = false
                }
                releasePlayerSafelyAsync(failedPlayer)
                true
            }
            try {
                preloadedPlayer = standby
                preloadedSongId = nextSong.id
                preloadedReady = false
                applyDataSource(standby, nextSource)
                standby.prepareAsync()
            } catch (e: Exception) {
                Log.d(TAG, "Standby preload skipped for ${nextSong.title}", e)
                if (preloadedPlayer === standby) {
                    preloadedPlayer = null
                    preloadedSongId = null
                    preloadedReady = false
                }
                releasePlayerSafelyAsync(standby)
            }
        }
    }

    private fun cacheSongInBackground(song: Song) {
        val url = song.audioUrl.trim()
        if (!url.startsWith("http")) return
        val target = File(cacheDir, "${song.id}.m4a")
        if (target.exists() && target.length() > MIN_VALID_CACHE_BYTES) return
        if (activeCacheJobs.containsKey(song.id)) return

        val job = scope.launch(Dispatchers.IO) {
            val tmp = File(cacheDir, "${song.id}.tmp")
            try {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) R4music/1.0")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        resp.body?.byteStream()?.use { input ->
                            tmp.outputStream().use { out -> input.copyTo(out, bufferSize = 16 * 1024) }
                        }
                        if (tmp.length() > MIN_VALID_CACHE_BYTES) {
                            tmp.renameTo(target)
                            trimCacheIfNeeded()
                        } else {
                            tmp.delete()
                        }
                    } else {
                        tmp.delete()
                    }
                }
            } catch (e: Exception) {
                tmp.delete()
                Log.d(TAG, "Background audio cache skipped for ${song.id}: ${e.message}")
            } finally {
                activeCacheJobs.remove(song.id)
            }
        }
        activeCacheJobs[song.id] = job
    }

    private fun trimCacheIfNeeded() {
        val files = cacheDir.listFiles { f -> f.isFile && f.name.endsWith(".m4a") } ?: return
        if (files.size <= MAX_CACHE_FILES) return
        files.sortedBy { it.lastModified() }
            .take(files.size - MAX_CACHE_FILES)
            .forEach { it.delete() }
    }

    private fun applyDataSource(mp: MediaPlayer, source: String) {
        when {
            source.startsWith("http://") || source.startsWith("https://") -> {
                mp.setDataSource(
                    context,
                    Uri.parse(source),
                    mapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 14) R4music/1.0")
                )
            }
            source.startsWith("content://") -> {
                mp.setDataSource(context, Uri.parse(source))
            }
            else -> {
                mp.setDataSource(source)
            }
        }
    }

    private fun seekPlayerSmooth(mp: MediaPlayer, positionMs: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            mp.seekTo(positionMs, MediaPlayer.SEEK_CLOSEST)
        } else {
            mp.seekTo(positionMs.toInt())
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: run {
            _state.value.currentSong?.let {
                playSong(it, _state.value.queue, startPositionMs = _state.value.positionMs)
            }
            return
        }
        try {
            if (mp.isPlaying) {
                val exactPos = try {
                    mp.currentPosition.toLong().coerceAtLeast(0L)
                } catch (_: IllegalStateException) {
                    _state.value.positionMs
                }
                mp.pause()
                _state.update { it.copy(playing = false, positionMs = exactPos) }
                onPlaybackPaused?.invoke(_state.value)
            } else {
                mp.start()
                _state.update { it.copy(playing = true) }
                startProgressTicker()
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "MediaPlayer togglePlayPause state issue", e)
            _state.value.currentSong?.let {
                playSong(it, _state.value.queue, startPositionMs = _state.value.positionMs)
            }
        }
    }

    /**
     * Immediately halts all playback and cancels pending buffers when Admin locks the user or app.
     */
    fun forceStopForLock() {
        loadJob?.cancel()
        preloadJob?.cancel()
        val mp = mediaPlayer
        if (mp != null) {
            try {
                if (mp.isPlaying) {
                    val exactPos = try {
                        mp.currentPosition.toLong().coerceAtLeast(0L)
                    } catch (_: IllegalStateException) {
                        _state.value.positionMs
                    }
                    mp.pause()
                    _state.update { it.copy(playing = false, buffering = false, positionMs = exactPos) }
                } else {
                    _state.update { it.copy(playing = false, buffering = false) }
                }
            } catch (_: IllegalStateException) {
                _state.update { it.copy(playing = false, buffering = false) }
            }
        } else {
            _state.update { it.copy(playing = false, buffering = false) }
        }
        releaseCurrentPlayerAsync()
        releasePreloadedPlayerAsync()
    }

    fun seekTo(positionMs: Long, notifyCompleted: Boolean = true) {
        val mp = mediaPlayer ?: return
        try {
            val safeTarget = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
            seekPlayerSmooth(mp, safeTarget)
            _state.update { it.copy(positionMs = safeTarget) }
            if (notifyCompleted) {
                onSeekCompleted?.invoke(_state.value)
            }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Seek ignored in invalid state", e)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        try {
            mediaPlayer?.setVolume(clamped, clamped)
        } catch (_: IllegalStateException) {
        }
        _state.update { it.copy(volume = clamped) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        _state.update { it.copy(shuffleEnabled = enabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun addToQueue(song: Song) {
        _state.update { state ->
            if (state.queue.any { it.id == song.id }) state
            else state.copy(queue = state.queue + song)
        }
    }

    fun appendQueueSongs(newSongs: List<Song>) {
        if (newSongs.isEmpty()) return
        _state.update { state ->
            val existingIds = state.queue.mapTo(HashSet()) { it.id }
            val uniqueToAdd = newSongs.filter { it.id !in existingIds }
            if (uniqueToAdd.isEmpty()) state
            else state.copy(queue = state.queue + uniqueToAdd)
        }
    }

    fun updateEnhancer(transform: (AudioEnhancerSettings) -> AudioEnhancerSettings) {
        _state.update { state ->
            val updated = transform(state.enhancer)
            enhancerEngine.applySettings(updated)
            state.copy(enhancer = updated)
        }
    }

    fun toggleEnhance() {
        updateEnhancer { it.copy(enhanceEnabled = !it.enhanceEnabled) }
    }

    fun selectSoundMode(mode: com.example.model.SoundMode) {
        updateEnhancer {
            it.copy(
                enhanceEnabled = true,
                soundMode = mode,
                preset = EqPreset.BALANCED,
                eqBandsDb = EqPreset.BALANCED.bandsDb
            )
        }
    }

    fun selectEqPreset(preset: EqPreset) {
        updateEnhancer {
            it.copy(
                enhanceEnabled = true,
                preset = preset,
                eqBandsDb = preset.bandsDb
            )
        }
    }

    fun setEqBand(bandIndex: Int, gainDb: Float) {
        updateEnhancer { current ->
            val updatedBands = current.eqBandsDb.toMutableList()
            if (bandIndex in updatedBands.indices) {
                updatedBands[bandIndex] = gainDb.coerceIn(-12f, 12f)
            }
            current.copy(
                enhanceEnabled = true,
                preset = EqPreset.CUSTOM,
                eqBandsDb = updatedBands
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.playing) {
                    try {
                        val pos = mp.currentPosition.toLong()
                        val reportedMs = mp.duration.toLong()
                        val dur = if (reportedMs > 100_000L) reportedMs else maxOf(reportedMs, _state.value.durationMs)
                        _state.update { it.copy(positionMs = pos, durationMs = dur) }
                    } catch (_: IllegalStateException) {
                    }
                }
                delay(250L)
            }
        }
    }

    private fun releaseCurrentPlayerAsync() {
        progressJob?.cancel()
        progressJob = null
        enhancerEngine.releaseEffects()
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            releasePlayerSafelyAsync(old)
        }
    }

    private fun releasePreloadedPlayerAsync() {
        val old = preloadedPlayer
        preloadedPlayer = null
        preloadedSongId = null
        preloadedReady = false
        if (old != null) {
            releasePlayerSafelyAsync(old)
        }
    }

    private fun releasePlayerSafelyAsync(player: MediaPlayer) {
        scope.launch(Dispatchers.IO) {
            try {
                player.setOnPreparedListener(null)
                player.setOnCompletionListener(null)
                player.setOnErrorListener(null)
                if (player.isPlaying) player.stop()
            } catch (_: IllegalStateException) {
            }
            try {
                player.release()
            } catch (_: Exception) {
            }
        }
    }

    fun release() {
        loadJob?.cancel()
        preloadJob?.cancel()
        activeCacheJobs.values.forEach { it.cancel() }
        activeCacheJobs.clear()
        releaseCurrentPlayerAsync()
        releasePreloadedPlayerAsync()
    }
}
