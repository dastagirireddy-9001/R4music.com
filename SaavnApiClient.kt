package com.example.network

import android.text.Html
import android.util.Log
import com.example.model.Album
import com.example.model.Artist
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Collections
import java.util.concurrent.TimeUnit

private const val TAG = "SaavnApiClient"

data class SaavnHomeFeed(
    val trendingTelugu: List<Song>,
    val newReleases: List<Album>,
    val hindiHits: List<Song>,
    val topArtists: List<Artist>,
    val usedFallback: Boolean = false
)

object SaavnApiClient {
    private const val PROXY = "https://corsproxy.io/?url="
    private const val PRIMARY_BASE_URL = "https://saavn.sumit.co/api"
    private const val LEGACY_BASE_URL = "https://saavn.dev/api"
    private const val BASE_URL = PRIMARY_BASE_URL

    private const val TRENDING_TELUGU_HITS_PATH = "/search/songs?query=telugu%20hits&page=1&limit=30"
    private const val FALLBACK_1_TELUGU_HITS_PATH = "/search/songs?query=telugu%20hits"
    private const val FALLBACK_2_TELUGU_PATH = "/search/songs?query=telugu&page=1&limit=30"
    private const val FALLBACK_3_LATEST_TELUGU_PATH = "/search/songs?query=latest%20telugu&page=1&limit=30"

    private const val NEW_RELEASES_SAAVN_PATH = "/search/albums?query=new%20telugu%20releases&page=1&limit=20"
    private const val HINDI_HITS_PATH = "/search/songs?query=hindi%20hits&page=1&limit=20"

    private const val MIN_FULL_SONG_DURATION_SEC = 120L

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    internal fun buildProxiedUrl(targetUrl: String): String {
        return PROXY + URLEncoder.encode(targetUrl, "UTF-8")
    }

    suspend fun fetchHomeFeed(): Result<SaavnHomeFeed> = withContext(Dispatchers.IO) {
        try {
            val artistsMap = Collections.synchronizedMap(linkedMapOf<String, Artist>())
            var usedFallback = false

            val trendingTelugu = try {
                fetchSaavnSongsWithProxy(TRENDING_TELUGU_HITS_PATH, "Telugu", artistsMap)
            } catch (primaryErr: Exception) {
                logApi("Primary Saavn telugu hits failed (${primaryErr.message}), trying Saavn fallbacks...")
                usedFallback = true
                try {
                    fetchSaavnSongsWithFallbacks(artistsMap)
                } catch (_: Exception) {
                    logApi("Community wrappers rate-limited/unavailable, fetching direct from JioSaavn...")
                    JioSaavnWebApi.searchSongs(client, "telugu hits", limit = 30, defaultLanguage = "Telugu")
                        .ifEmpty { JioSaavnWebApi.searchSongs(client, "telugu", limit = 30, defaultLanguage = "Telugu") }
                }
            }

            val hindiHits = try {
                fetchSaavnSongsWithProxy(HINDI_HITS_PATH, "Hindi", artistsMap)
            } catch (e: Exception) {
                logApi("Saavn Hindi Hits wrapper failed (${e.message}), trying direct JioSaavn...")
                usedFallback = true
                try {
                    JioSaavnWebApi.searchSongs(client, "hindi hits", limit = 20, defaultLanguage = "Hindi")
                } catch (_: Exception) {
                    emptyList()
                }
            }

            val newReleases = try {
                fetchSaavnAlbumsWithProxy(NEW_RELEASES_SAAVN_PATH, artistsMap)
            } catch (e: Exception) {
                logApi("Saavn New Releases wrapper failed (${e.message}), trying direct JioSaavn albums...")
                usedFallback = true
                try {
                    JioSaavnWebApi.searchAlbums(client, "new telugu releases", limit = 20)
                        .ifEmpty { deriveAlbumsFromSongs(trendingTelugu) }
                } catch (_: Exception) {
                    deriveAlbumsFromSongs(trendingTelugu)
                }
            }

            if (trendingTelugu.isEmpty() && hindiHits.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Loading full songs from Saavn..."))
            }

            val topArtists = synchronized(artistsMap) {
                artistsMap.values.toList().take(20)
                    .ifEmpty { JioSaavnWebApi.extractArtistsFromSongs(trendingTelugu + hindiHits) }
            }
            Result.success(
                SaavnHomeFeed(
                    trendingTelugu = trendingTelugu,
                    newReleases = newReleases.ifEmpty { deriveAlbumsFromSongs(trendingTelugu) },
                    hindiHits = hindiHits,
                    topArtists = topArtists,
                    usedFallback = usedFallback
                )
            )
        } catch (e: Exception) {
            logApi("fetchHomeFeed error: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun searchSongs(query: String, limit: Int = 30): Result<List<Song>> =
        searchSongsPage(query = query, page = 1, limit = limit, defaultLanguage = "Telugu")

    suspend fun searchSongsPage(
        query: String,
        page: Int = 1,
        limit: Int = 50,
        defaultLanguage: String = "Telugu"
    ): Result<List<Song>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())
        val safePage = page.coerceAtLeast(1)

        val encodedQuery = URLEncoder.encode(trimmed, "UTF-8").replace("+", "%20")
        val saavnSearchPath = "/search/songs?query=$encodedQuery&page=$safePage&limit=$limit"
        val saavnSimpleSearchPath = "/search/songs?query=$encodedQuery"

        return@withContext try {
            val primary = fetchSaavnSongsWithProxy(saavnSearchPath, defaultLanguage = defaultLanguage, artistsOut = null)
            Result.success(primary)
        } catch (e: Exception) {
            logApi("Saavn search failed for '$trimmed' page=$safePage (${e.message}), trying direct JioSaavn...")
            try {
                val directSongs = JioSaavnWebApi.searchSongs(
                    client = client,
                    query = trimmed,
                    limit = limit,
                    defaultLanguage = defaultLanguage,
                    page = safePage
                )
                if (directSongs.isNotEmpty()) {
                    Result.success(directSongs)
                } else if (safePage == 1) {
                    val secondary = fetchSaavnSongsWithProxy(saavnSimpleSearchPath, defaultLanguage = defaultLanguage, artistsOut = null)
                    Result.success(secondary)
                } else {
                    Result.success(emptyList())
                }
            } catch (e3: Exception) {
                logApi("Direct JioSaavn search failed for '$trimmed' page=$safePage: ${e3.message}")
                Result.failure(e3)
            }
        }
    }

    data class MegaPlaylistBatch(
        val newSongs: List<Song>,
        val nextCursorIndex: Int,
        val hasMore: Boolean
    )

    private const val MIN_MEGA_HIT_DURATION_SEC = 150L
    private val BLOCKED_REMIX_DJ_REGEX = Regex(
        "\\b(remix|dj|lofi|lo-fi|lo\\s*fi|slowed|reverb|mashup|karaoke|8d|ringtone|sped\\s*up|cover\\s*version|instrumental)\\b",
        RegexOption.IGNORE_CASE
    )
    private val BLOCKED_LOFI_PLAYLIST_REGEX = Regex(
        "\\b(remix|dj|mashup|karaoke|8d|ringtone|sped\\s*up)\\b",
        RegexOption.IGNORE_CASE
    )
    private val LOWER_BITRATE_SUFFIX_REGEX = Regex("_(12|48|96|160)\\.(mp4|m4a|mp3)(\\?.*)?$", RegexOption.IGNORE_CASE)

    internal fun isGoodMegaPlaylistSong(song: Song, allowLofi: Boolean = false): Boolean {
        if (song.durationSec <= MIN_MEGA_HIT_DURATION_SEC) return false
        val audio = song.audioUrl.trim()
        if (audio.isBlank()) return false
        // Require 320kbps (reject explicit lower-bitrate _12/_48/_96/_160 streams)
        if (LOWER_BITRATE_SUFFIX_REGEX.containsMatchIn(audio)) return false

        val metadataText = "${song.title} ${song.albumName} ${song.artistName} ${song.genre}"
        val blockedRegex = if (allowLofi) BLOCKED_LOFI_PLAYLIST_REGEX else BLOCKED_REMIX_DJ_REGEX
        if (blockedRegex.containsMatchIn(metadataText)) return false

        return true
    }

    internal fun normalizedSongDedupKey(song: Song): String {
        val cleanTitle = song.title
            .lowercase()
            .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
            .replace(Regex("[^a-z0-9]"), "")
        val cleanArtist = song.artistName
            .lowercase()
            .substringBefore(",")
            .replace(Regex("[^a-z0-9]"), "")
        return "${cleanTitle}|${cleanArtist}"
    }

    /**
     * Fetches up to [targetBatchSize] (default 50) unique hit songs (>150s, 320kbps,
     * no Remix/DJ/LoFi/Slowed, no duplicates) for a Mega Playlist by advancing through
     * its multi-query rotation + API page numbers (page 1, 2, 3, 4... endless).
     */
    suspend fun fetchMegaPlaylistBatch(
        spec: com.example.model.MegaPlaylistSpec,
        startCursorIndex: Int,
        existingIds: Set<String>,
        targetBatchSize: Int = 50
    ): Result<MegaPlaylistBatch> = withContext(Dispatchers.IO) {
        val queries = spec.queries
        if (queries.isEmpty()) {
            return@withContext Result.success(MegaPlaylistBatch(emptyList(), startCursorIndex, hasMore = false))
        }

        val allowLofi = spec.id == "amazon_ultra_hd_lofi"
        val seenIds = HashSet(existingIds)
        val seenKeys = HashSet<String>()
        val collected = mutableListOf<Song>()
        var cursor = startCursorIndex.coerceAtLeast(0)
        var consecutiveEmpty = 0
        var lastError: Throwable? = null
        val maxStepsPerBatch = 6

        for (step in 0 until maxStepsPerBatch) {
            if (collected.size >= targetBatchSize) break
            val queryIdx = cursor % queries.size
            val apiPage = (cursor / queries.size) + 1
            val query = queries[queryIdx]

            val res = searchSongsPage(
                query = query,
                page = apiPage,
                limit = targetBatchSize,
                defaultLanguage = spec.language
            )
            cursor++

            val fetched = res.getOrNull()
            if (fetched == null) {
                lastError = res.exceptionOrNull()
                consecutiveEmpty++
                if (consecutiveEmpty >= 3) break
                continue
            }

            // Good Songs Only: >150s, 320kbps, NO Remix/DJ/LoFi/Slowed, prioritize popular hit songs
            val filtered = fetched
                .filter { song -> isGoodMegaPlaylistSong(song, allowLofi = allowLofi) }
                .sortedByDescending { it.playCount }

            // Drop low/flop obscurity tracks if high-play hits are available in this page
            val popularHits = filtered.filter { it.playCount >= 50_000L }
            val candidates = if (popularHits.size >= 8) popularHits else filtered

            val fresh = candidates.filter { song ->
                val dedupKey = normalizedSongDedupKey(song)
                seenIds.add(song.id) && (dedupKey == "|" || seenKeys.add(dedupKey))
            }

            if (fresh.isEmpty()) {
                consecutiveEmpty++
                if (consecutiveEmpty >= 3) break
            } else {
                consecutiveEmpty = 0
                collected.addAll(fresh)
            }
        }

        if (collected.isEmpty() && lastError != null) {
            Result.failure(lastError)
        } else {
            val hasMore = collected.isNotEmpty() || consecutiveEmpty < 3
            Result.success(
                MegaPlaylistBatch(
                    newSongs = collected.take(targetBatchSize),
                    nextCursorIndex = cursor,
                    hasMore = hasMore
                )
            )
        }
    }

    /**
     * Fetches full song details from /api/songs?id={SONG_ID} (via active Saavn host & proxy fallback)
     * and falls back to JioSaavnWebApi song.getDetails for 320kbps stream URL.
     */
    suspend fun fetchSongDetailsById(songId: String): Song? = withContext(Dispatchers.IO) {
        val cleanId = songId.trim()
        if (cleanId.isBlank()) return@withContext null
        val encodedId = URLEncoder.encode(cleanId, "UTF-8")
        val detailPath = "/songs?id=$encodedId"
        try {
            val root = getJsonWithProxyAndDirect(detailPath)
            val parsed = parseSongDetailsResponse(root, defaultLanguage = "Telugu")
            if (parsed != null) return@withContext parsed
        } catch (e: Exception) {
            logApi("fetchSongDetailsById wrapper failed for $cleanId: ${e.message}")
        }
        try {
            JioSaavnWebApi.fetchSongById(client, cleanId, defaultLanguage = "Telugu")
        } catch (e: Exception) {
            logApi("Direct JioSaavn fetchSongById failed for $cleanId: ${e.message}")
            null
        }
    }

    suspend fun fetchAlbumSongs(albumId: String, albumTitleFallback: String): Result<List<Song>> = withContext(Dispatchers.IO) {
        val path = "/albums?id=${URLEncoder.encode(albumId, "UTF-8")}"
        try {
            val root = getJsonWithProxyAndDirect(path)
            val data = root.optJSONObject("data")
            val songsArray = data?.optJSONArray("songs")
            val parsed = parseAndUpgradeFullSongs(songsArray, defaultLanguage = "Telugu", artistsOut = null)
            if (parsed.isNotEmpty()) {
                return@withContext Result.success(parsed)
            }
        } catch (e: Exception) {
            logApi("Saavn album wrapper failed for $albumId: ${e.message}")
        }
        try {
            val direct = JioSaavnWebApi.fetchAlbumSongs(client, albumId)
            if (direct.isNotEmpty()) return@withContext Result.success(direct)
        } catch (e: Exception) {
            logApi("Direct JioSaavn album failed for $albumId: ${e.message}")
        }
        val query = albumTitleFallback.ifBlank { "telugu hits" }
        searchSongs(query, limit = 20)
    }

    suspend fun fetchArtistSongs(artistId: String, artistNameFallback: String): Result<List<Song>> = withContext(Dispatchers.IO) {
        val path = "/artists/${URLEncoder.encode(artistId, "UTF-8")}/songs?page=0"
        try {
            val root = getJsonWithProxyAndDirect(path)
            val data = root.optJSONObject("data")
            val songsArray = data?.optJSONArray("songs") ?: data?.optJSONArray("results")
            val parsed = parseAndUpgradeFullSongs(songsArray, defaultLanguage = "Telugu", artistsOut = null)
            if (parsed.isNotEmpty()) {
                return@withContext Result.success(parsed)
            }
        } catch (e: Exception) {
            logApi("Saavn artist songs failed for $artistId: ${e.message}")
        }
        val query = artistNameFallback.ifBlank { "telugu hits" }
        searchSongs(query, limit = 20)
    }

    private suspend fun fetchSaavnSongsWithProxy(
        saavnPath: String,
        defaultLanguage: String,
        artistsOut: MutableMap<String, Artist>?
    ): List<Song> {
        val root = getJsonWithProxyAndDirect(saavnPath)
        val data = root.optJSONObject("data")
        val results = data?.optJSONArray("results") ?: data?.optJSONArray("songs")
        val songs = parseAndUpgradeFullSongs(results, defaultLanguage, artistsOut)
        if (songs.isEmpty()) {
            throw IllegalStateException("Saavn returned 0 full songs (>120s) for $saavnPath")
        }
        return songs
    }

    private suspend fun fetchSaavnSongsWithFallbacks(artistsOut: MutableMap<String, Artist>?): List<Song> {
        val candidates = listOf(
            FALLBACK_1_TELUGU_HITS_PATH,
            FALLBACK_2_TELUGU_PATH,
            FALLBACK_3_LATEST_TELUGU_PATH
        )
        var lastError: Exception? = null
        for (candidate in candidates) {
            try {
                logApi("Trying Saavn fallback: $candidate")
                val songs = fetchSaavnSongsWithProxy(candidate, "Telugu", artistsOut)
                if (songs.isNotEmpty()) return songs
            } catch (e: Exception) {
                lastError = e
                logApi("Saavn fallback failed ($candidate): ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("All Saavn fallback URLs failed")
    }

    private suspend fun parseAndUpgradeFullSongs(
        array: JSONArray?,
        defaultLanguage: String,
        artistsOut: MutableMap<String, Artist>?
    ): List<Song> {
        val parsed = parseSaavnSongArray(array, defaultLanguage, artistsOut)
        if (parsed.isEmpty()) return emptyList()

        // If search returned lower quality (missing 320kbps downloadUrl[4]), call /api/songs?id={SONG_ID}
        val needsUpgrade = parsed.filter { !it.hasHighest320Url }
        if (needsUpgrade.isEmpty()) {
            return parsed.map { it.song }
        }

        val upgradedById = coroutineScope {
            needsUpgrade.take(15).map { item ->
                async {
                    val detailSong = fetchSongDetailsById(item.song.id)
                    item.song.id to detailSong
                }
            }.awaitAll().toMap()
        }

        return parsed.mapNotNull { item ->
            val upgraded = upgradedById[item.song.id]
            val finalSong = upgraded ?: item.song
            if (finalSong.durationSec > MIN_FULL_SONG_DURATION_SEC && finalSong.audioUrl.isNotBlank()) {
                finalSong
            } else {
                null
            }
        }
    }

    internal data class ParsedSongItem(
        val song: Song,
        val hasHighest320Url: Boolean
    )

    internal fun parseSongDetailsResponse(root: JSONObject, defaultLanguage: String = "Telugu"): Song? {
        val dataArray = root.optJSONArray("data")
        val arrayToParse = when {
            dataArray != null -> dataArray
            root.optJSONObject("data") != null -> JSONArray().put(root.optJSONObject("data"))
            else -> return null
        }
        val list = parseSaavnSongArray(arrayToParse, defaultLanguage, artistsOut = null)
        return list.firstOrNull()?.song
    }

    internal fun parseSaavnSongArray(
        array: JSONArray?,
        defaultLanguage: String,
        artistsOut: MutableMap<String, Artist>?
    ): List<ParsedSongItem> {
        if (array == null) return emptyList()
        val items = mutableListOf<ParsedSongItem>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val title = decodeHtmlCompat(obj.optString("name")).ifBlank { continue }

            // Requirement 4: Skip songs < 100s; only show full songs where duration > 120 seconds.
            val durationSec = parseDurationSecOrNull(obj) ?: continue
            if (durationSec <= MIN_FULL_SONG_DURATION_SEC) {
                logApi("Skipping short track '$title' (${durationSec}s <= 120s)")
                continue
            }

            val downloadArray = obj.optJSONArray("downloadUrl")
            val audioUrl = extractAudioUrl(downloadArray)
            if (audioUrl.isBlank()) continue
            val has320 = !downloadArray?.optJSONObject(4)?.let { readUrlField(it) }.isNullOrBlank()

            val coverUrl = extractCoverUrl(obj.optJSONArray("image"))

            val primaryArr = obj.optJSONObject("artists")?.optJSONArray("primary")
            val firstArtistObj = primaryArr?.optJSONObject(0)
            val artistId = firstArtistObj?.optString("id").orEmpty().ifBlank { "art_${id.take(8)}" }
            val artistName = decodeHtmlCompat(firstArtistObj?.optString("name").orEmpty()).ifBlank { "Unknown Artist" }

            val albumObj = obj.optJSONObject("album")
            val albumId = albumObj?.optString("id").orEmpty().ifBlank { "alb_${id.take(8)}" }
            val albumName = decodeHtmlCompat(albumObj?.optString("name").orEmpty()).ifBlank { "Single" }

            val language = formatLanguage(obj.optString("language"), fallback = defaultLanguage)
            val year = obj.optString("year").toLongOrNull()
                ?: obj.optLong("year", 2025L).takeIf { it > 1900L }
                ?: 2025L
            val playCount = obj.optLong("playCount", 0L).coerceAtLeast(0L)
            val label = decodeHtmlCompat(obj.optString("label"))
            val genre = inferGenre(label, albumName, language)
            val mood = inferMood(title, albumName)

            if (artistsOut != null && firstArtistObj != null && !artistsOut.containsKey(artistId)) {
                val artistImg = extractCoverUrl(firstArtistObj.optJSONArray("image")).ifBlank { coverUrl }
                artistsOut[artistId] = Artist(
                    id = artistId,
                    name = artistName,
                    bio = "Streaming full tracks in $language on R4music.",
                    photoUrl = artistImg,
                    primaryLanguage = language,
                    genres = listOf(genre, "Cinema & Private"),
                    monthlyListeners = if (playCount > 0L) formatListeners(playCount) else "Popular"
                )
            }

            items += ParsedSongItem(
                song = Song(
                    id = id,
                    title = title,
                    artistId = artistId,
                    artistName = artistName,
                    albumId = albumId,
                    albumName = albumName,
                    language = language,
                    genre = genre,
                    mood = mood,
                    releaseYear = year,
                    durationSec = durationSec,
                    coverUrl = coverUrl,
                    audioUrl = audioUrl,
                    playCount = playCount,
                    published = true,
                    aiStory = "",
                    lyricsSnippet = if (label.isNotBlank()) "Label: $label" else "",
                    createdBy = "saavn"
                ),
                hasHighest320Url = has320
            )
        }
        return items
    }

    /**
     * Requirement 5 (prev) / cover extraction: image[2].url -> image[1].url -> image[0].url
     */
    internal fun extractCoverUrl(imageArray: JSONArray?): String {
        if (imageArray == null || imageArray.length() == 0) return ""
        for (idx in intArrayOf(2, 1, 0)) {
            val candidate = imageArray.optJSONObject(idx)?.let { readUrlField(it) }
            if (!candidate.isNullOrBlank()) return candidate
        }
        for (idx in imageArray.length() - 1 downTo 0) {
            val candidate = imageArray.optJSONObject(idx)?.let { readUrlField(it) }
            if (!candidate.isNullOrBlank()) return candidate
        }
        return ""
    }

    /**
     * Requirement 3: audioUrl MUST be downloadUrl[4].url (320kbps FULL song).
     * If downloadUrl[4] does not exist, use downloadUrl[3].url, then [2], then [1].
     * NEVER use previewUrl.
     */
    internal fun extractAudioUrl(downloadArray: JSONArray?): String {
        if (downloadArray == null || downloadArray.length() == 0) return ""
        for (idx in intArrayOf(4, 3, 2, 1)) {
            val candidate = downloadArray.optJSONObject(idx)?.let { readUrlField(it) }
            if (!candidate.isNullOrBlank()) return candidate
        }
        return ""
    }

    internal fun parseDurationSecOrNull(obj: JSONObject): Long? {
        if (!obj.has("duration") || obj.isNull("duration")) return null
        val raw = obj.opt("duration")
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull()
            else -> null
        }
    }

    private fun readUrlField(obj: JSONObject): String {
        return obj.optString("url").ifBlank { obj.optString("link") }.trim()
    }

    private fun fetchSaavnAlbumsWithProxy(
        saavnUrl: String,
        artistsOut: MutableMap<String, Artist>?
    ): List<Album> {
        val root = getJsonWithProxyAndDirect(saavnUrl)
        val data = root.optJSONObject("data")
        val results = data?.optJSONArray("results") ?: return emptyList()
        val albums = mutableListOf<Album>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val title = decodeHtmlCompat(obj.optString("name")).ifBlank { continue }
            val cover = extractCoverUrl(obj.optJSONArray("image"))
            val year = obj.optString("year").toIntOrNull()
                ?: obj.optInt("year", 2025).takeIf { it > 1900 }
                ?: 2025
            val language = formatLanguage(obj.optString("language"), fallback = "Telugu")

            val primaryArr = obj.optJSONObject("artists")?.optJSONArray("primary")
            val firstArtistObj = primaryArr?.optJSONObject(0)
            val artistId = firstArtistObj?.optString("id").orEmpty().ifBlank { "art_${id.take(8)}" }
            val artistName = decodeHtmlCompat(firstArtistObj?.optString("name").orEmpty()).ifBlank { "Various Artists" }

            if (artistsOut != null && firstArtistObj != null && !artistsOut.containsKey(artistId)) {
                val artistPhoto = extractCoverUrl(firstArtistObj.optJSONArray("image")).ifBlank { cover }
                artistsOut[artistId] = Artist(
                    id = artistId,
                    name = artistName,
                    bio = "Featured $language music artist on R4music via JioSaavn.",
                    photoUrl = artistPhoto,
                    primaryLanguage = language,
                    genres = listOf("Cinema", "Independent"),
                    monthlyListeners = "Trending"
                )
            }

            albums += Album(
                id = id,
                title = title,
                artistId = artistId,
                artistName = artistName,
                coverUrl = cover,
                releaseYear = year,
                language = language,
                genre = "New Release"
            )
        }
        if (albums.isEmpty()) throw IllegalStateException("Saavn returned 0 albums")
        return albums
    }

    private fun getJsonWithProxyAndDirect(saavnPath: String): JSONObject {
        val primaryUrl = "$PRIMARY_BASE_URL$saavnPath"
        val legacyUrl = "$LEGACY_BASE_URL$saavnPath"
        val candidates = listOf(
            primaryUrl,
            buildProxiedUrl(primaryUrl),
            buildProxiedUrl(legacyUrl),
            legacyUrl
        )
        var lastError: Exception? = null
        for (candidate in candidates) {
            try {
                return getJsonRaw(candidate)
            } catch (e: Exception) {
                lastError = e
                logApi("Endpoint failed ($candidate): ${e.message}")
            }
        }
        throw lastError ?: IllegalStateException("All Saavn endpoints failed for $saavnPath")
    }

    private fun getJsonRaw(requestUrl: String): JSONObject {
        logApi("GET $requestUrl")
        val req = Request.Builder()
            .url(requestUrl)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 Chrome/124.0.0.0 Mobile Safari/537.36")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            logApi("HTTP ${resp.code} from $requestUrl | body[0..280]=${body.take(280)}")
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code}")
            }
            if (body.isBlank()) {
                throw IllegalStateException("Empty API response")
            }
            return JSONObject(body)
        }
    }

    private fun logApi(message: String) {
        try {
            Log.d(TAG, message)
        } catch (_: Throwable) {
            // Safe when running under plain JUnit without Android Looper/Log mock
        }
        println("[$TAG] $message")
    }

    private fun deriveAlbumsFromSongs(songs: List<Song>): List<Album> {
        return songs.distinctBy { it.albumId }.take(20).map { song ->
            Album(
                id = song.albumId,
                title = song.albumName,
                artistId = song.artistId,
                artistName = song.artistName,
                coverUrl = song.coverUrl,
                releaseYear = song.releaseYear.toInt(),
                language = song.language,
                genre = song.genre
            )
        }
    }

    private fun formatLanguage(raw: String, fallback: String): String {
        val clean = raw.trim()
        if (clean.isBlank()) return fallback
        return clean.replaceFirstChar { it.uppercase() }
    }

    private fun inferGenre(label: String, albumName: String, language: String): String {
        val combined = "$label $albumName".lowercase()
        return when {
            "remix" in combined || "dj" in combined -> "Remix / DJ"
            "lofi" in combined || "lo-fi" in combined -> "Lo-Fi"
            "devotional" in combined || "bhakti" in combined -> "Devotional"
            "folk" in combined || "dj folk" in combined -> "Folk"
            "indie" in combined || "single" in combined -> "Private / Indie"
            else -> "$language Cinema"
        }
    }

    private fun inferMood(title: String, albumName: String): String {
        val combined = "$title $albumName".lowercase()
        return when {
            "love" in combined || "prema" in combined || "ishq" in combined || "pyar" in combined -> "Romantic"
            "party" in combined || "mass" in combined || "beat" in combined || "dance" in combined -> "Party"
            "sad" in combined || "dard" in combined || "breakup" in combined || "alone" in combined -> "Sad"
            "chill" in combined || "night" in combined || "rain" in combined || "lofi" in combined -> "Chill"
            else -> "Trending"
        }
    }

    private fun formatListeners(plays: Long): String {
        return when {
            plays >= 1_000_000L -> String.format("%.1fM plays", plays / 1_000_000.0)
            plays >= 1_000L -> String.format("%.1fK plays", plays / 1_000.0)
            else -> "$plays plays"
        }
    }

    private fun decodeHtmlCompat(input: String): String {
        if (input.isBlank()) return ""
        return try {
            Html.fromHtml(input, Html.FROM_HTML_MODE_LEGACY).toString().trim()
        } catch (_: Throwable) {
            input
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replace("&#039;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .trim()
        }
    }
}
