package com.example.firebase

import android.util.Log
import com.example.model.Song
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiMusicRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiPlaylistResult(
    val title: String,
    val description: String,
    val moodTag: String,
    val songIds: List<String>
)

data class AiSearchResult(
    val intentSummary: String,
    val songIds: List<String>
)

data class AiDjResult(
    val djScript: String,
    val moodTag: String,
    val songIds: List<String>
)

class AiMusicRepository {
    private val playlistSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy playlist name"),
            "description" to Schema.string(description = "1-2 sentence vibe description"),
            "moodTag" to Schema.string(description = "Short 1-2 word mood tag"),
            "songIds" to Schema.array(
                items = Schema.string(),
                description = "Up to 10 matching song IDs selected strictly from the provided catalog"
            )
        )
    )

    private val searchSchema = Schema.obj(
        properties = mapOf(
            "intentSummary" to Schema.string(description = "Friendly 1-sentence explanation of understood intent"),
            "songIds" to Schema.array(
                items = Schema.string(),
                description = "Matching song IDs from the provided catalog ranked by relevance"
            )
        )
    )

    private val djSchema = Schema.obj(
        properties = mapOf(
            "djScript" to Schema.string(description = "Energetic 2-sentence AI DJ radio intro tailored to the listener's mood and history"),
            "moodTag" to Schema.string(description = "Mood label"),
            "songIds" to Schema.array(
                items = Schema.string(),
                description = "5 to 8 song IDs from the provided catalog forming a seamless DJ set"
            )
        )
    )

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun jsonConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryPlaylistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(playlistSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackPlaylistModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(playlistSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(searchSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(searchSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryDjModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = jsonConfig(djSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackDjModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = jsonConfig(djSchema, ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun catalogSummary(songs: List<Song>): String {
        return songs.joinToString("\n") { s ->
            "id=${s.id} | title=${s.title} | artist=${s.artistName} | lang=${s.language} | genre=${s.genre} | mood=${s.mood} | year=${s.releaseYear}"
        }
    }

    suspend fun streamSongStory(song: Song, onPartial: (String) -> Unit): String {
        val prompt = """
            Write an evocative 2-line story and emotional meaning for the song "${song.title}" by ${song.artistName}
            (Language: ${song.language}, Genre: ${song.genre}, Mood: ${song.mood}).
            Lyrics preview: ${song.lyricsSnippet.take(180)}
            Keep it strictly to 2 concise, poetic sentences without markdown or bullet points.
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }

    suspend fun generateMoodPlaylist(moodPrompt: String, catalog: List<Song>): AiPlaylistResult {
        val prompt = """
            Create a curated music playlist for the user's request: "$moodPrompt".
            Select up to 10 song IDs strictly from the catalog below that best fit the mood, activity, or language.
            If fewer than 10 songs match directly, include closely complementary vibes from the catalog so the playlist has 6-10 tracks.
            Catalog:
            ${catalogSummary(catalog)}
        """.trimIndent()

        val jsonStr = runWithFallback(primaryPlaylistModel, fallbackPlaylistModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        val validIds = catalog.map { it.id }.toSet()
        val arr = obj.getJSONArray("songIds")
        val ids = (0 until arr.length()).map { arr.getString(it) }.filter { it in validIds }.distinct().take(10)
        return AiPlaylistResult(
            title = obj.getString("title").take(80),
            description = obj.getString("description").take(300),
            moodTag = obj.optString("moodTag", "Custom Mix").take(40),
            songIds = ids.ifEmpty { catalog.take(6).map { it.id } }
        )
    }

    suspend fun aiIntentSearch(query: String, catalog: List<Song>): AiSearchResult {
        val prompt = """
            The user typed a natural-language music search: "$query".
            Understand their language, mood, genre, tempo, or activity intent (e.g., studying, gym, rainy night, Telugu, Hindi, English, Tamil).
            Return an intentSummary and the matching songIds from the catalog below ordered best-first.
            Catalog:
            ${catalogSummary(catalog)}
        """.trimIndent()

        val jsonStr = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        val validIds = catalog.map { it.id }.toSet()
        val arr = obj.getJSONArray("songIds")
        val ids = (0 until arr.length()).map { arr.getString(it) }.filter { it in validIds }.distinct()
        return AiSearchResult(
            intentSummary = obj.getString("intentSummary"),
            songIds = ids
        )
    }

    suspend fun runAiDj(
        moodOrPrompt: String,
        recentSongs: List<Song>,
        likedSongs: List<Song>,
        catalog: List<Song>
    ): AiDjResult {
        val historyNames = recentSongs.take(5).joinToString(", ") { "${it.title} (${it.language}/${it.mood})" }
        val likedNames = likedSongs.take(5).joinToString(", ") { "${it.title} (${it.artistName})" }
        val prompt = """
            You are R4music's live personal AI DJ.
            Listener request: "$moodOrPrompt"
            Recently played: ${historyNames.ifBlank { "None yet" }}
            Liked tracks: ${likedNames.ifBlank { "None yet" }}
            Pick 5 to 8 songIds strictly from the catalog below and write a vibrant 2-sentence DJ intro.
            Catalog:
            ${catalogSummary(catalog)}
        """.trimIndent()

        val jsonStr = runWithFallback(primaryDjModel, fallbackDjModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        val validIds = catalog.map { it.id }.toSet()
        val arr = obj.getJSONArray("songIds")
        val ids = (0 until arr.length()).map { arr.getString(it) }.filter { it in validIds }.distinct()
        return AiDjResult(
            djScript = obj.getString("djScript"),
            moodTag = obj.optString("moodTag", "AI DJ"),
            songIds = ids.ifEmpty { catalog.take(6).map { it.id } }
        )
    }

    suspend fun generateDailyMix(
        recentSongs: List<Song>,
        likedSongs: List<Song>,
        catalog: List<Song>
    ): AiPlaylistResult {
        val contextDesc = buildString {
            if (recentSongs.isNotEmpty()) {
                append("Recently played: ")
                append(recentSongs.take(6).joinToString(", ") { "${it.title} (${it.language}, ${it.mood})" })
                append(". ")
            }
            if (likedSongs.isNotEmpty()) {
                append("Liked songs: ")
                append(likedSongs.take(6).joinToString(", ") { "${it.title} (${it.genre})" })
            }
        }.ifBlank { "New listener exploring Telugu, Hindi, English, and Tamil hits." }

        val prompt = """
            Generate today's personalized "Daily Mix" playlist for an R4music listener.
            Listener profile: $contextDesc
            Pick 8 songIds strictly from the catalog below blending familiar favorites with fresh discoveries.
            Catalog:
            ${catalogSummary(catalog)}
        """.trimIndent()

        val jsonStr = runWithFallback(primaryPlaylistModel, fallbackPlaylistModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val obj = JSONObject(jsonStr)
        val validIds = catalog.map { it.id }.toSet()
        val arr = obj.getJSONArray("songIds")
        val ids = (0 until arr.length()).map { arr.getString(it) }.filter { it in validIds }.distinct().take(10)
        return AiPlaylistResult(
            title = obj.getString("title").take(80),
            description = obj.getString("description").take(300),
            moodTag = obj.optString("moodTag", "Daily Mix").take(40),
            songIds = ids.ifEmpty { catalog.take(8).map { it.id } }
        )
    }
}
