package com.example.local

import android.content.Context
import com.example.model.ResumePlaybackState
import com.example.model.Song
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persistent local storage (Android SharedPreferences equivalent of localStorage)
 * for exact playback resume ("resume_state") and last 10 Recently Played songs.
 */
class ResumeStateStorage(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveResumeState(state: ResumePlaybackState, syncCommit: Boolean = false) {
        val queueWindow = trimQueueAroundIndex(state.queue, state.currentIndex, MAX_SAVED_QUEUE_SIZE)
        val adjustedIndex = queueWindow.indexOfFirst { it.id == state.lastSongId }.coerceAtLeast(0)

        val queueArr = JSONArray()
        queueWindow.forEach { song -> queueArr.put(songToJson(song)) }

        val root = JSONObject().apply {
            put("lastSongId", state.lastSongId)
            put("lastSongTitle", state.lastSongTitle)
            put("lastSongArtist", state.lastSongArtist)
            put("lastSongCoverUrl", state.lastSongCoverUrl)
            put("lastPlaylistId", state.lastPlaylistId)
            put("lastPlaylistName", state.lastPlaylistName)
            put("currentTime", state.currentTimeSec.coerceAtLeast(0L))
            put("durationSec", state.durationSec.coerceAtLeast(1L))
            put("isPlaying", state.isPlaying)
            put("currentIndex", adjustedIndex)
            put("savedAtMs", state.savedAtMs)
            put("queue", queueArr)
        }

        val editor = prefs.edit().putString(KEY_RESUME_STATE, root.toString())
        if (syncCommit) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    fun loadResumeState(): ResumePlaybackState? {
        val raw = prefs.getString(KEY_RESUME_STATE, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val songId = root.optString("lastSongId").ifBlank { return null }
            val queueArr = root.optJSONArray("queue")
            val queue = mutableListOf<Song>()
            if (queueArr != null) {
                for (i in 0 until queueArr.length()) {
                    val obj = queueArr.optJSONObject(i) ?: continue
                    jsonToSong(obj)?.let { queue.add(it) }
                }
            }
            if (queue.isEmpty()) return null
            val matchedIndex = queue.indexOfFirst { it.id == songId }.takeIf { it >= 0 }
                ?: root.optInt("currentIndex", 0).coerceIn(0, queue.lastIndex)
            val matchedSong = queue[matchedIndex]

            val durationSec = root.optLong("durationSec", matchedSong.durationSec)
                .coerceAtLeast(matchedSong.durationSec.coerceAtLeast(1L))
            val currentTime = root.optLong("currentTime", 0L).coerceIn(0L, durationSec)

            ResumePlaybackState(
                lastSongId = matchedSong.id,
                lastSongTitle = root.optString("lastSongTitle").ifBlank { matchedSong.title },
                lastSongArtist = root.optString("lastSongArtist").ifBlank { matchedSong.artistName },
                lastSongCoverUrl = root.optString("lastSongCoverUrl").ifBlank { matchedSong.coverUrl },
                lastPlaylistId = root.optString("lastPlaylistId"),
                lastPlaylistName = root.optString("lastPlaylistName"),
                currentTimeSec = currentTime,
                durationSec = durationSec,
                isPlaying = root.optBoolean("isPlaying", false),
                currentIndex = matchedIndex,
                queue = queue,
                savedAtMs = root.optLong("savedAtMs", System.currentTimeMillis())
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearResumeState() {
        prefs.edit().remove(KEY_RESUME_STATE).apply()
    }

    fun saveRecentlyPlayed(songs: List<Song>) {
        val capped = songs.distinctBy { it.id }.take(MAX_RECENTLY_PLAYED)
        val arr = JSONArray()
        capped.forEach { arr.put(songToJson(it)) }
        prefs.edit().putString(KEY_RECENTLY_PLAYED, arr.toString()).apply()
    }

    fun loadRecentlyPlayed(): List<Song> {
        val raw = prefs.getString(KEY_RECENTLY_PLAYED, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<Song>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                jsonToSong(obj)?.let { list.add(it) }
            }
            list.distinctBy { it.id }.take(MAX_RECENTLY_PLAYED)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun trimQueueAroundIndex(queue: List<Song>, index: Int, maxSize: Int): List<Song> {
        if (queue.size <= maxSize) return queue
        val safeIdx = index.coerceIn(0, queue.lastIndex)
        val half = maxSize / 2
        val start = (safeIdx - half).coerceAtLeast(0).coerceAtMost((queue.size - maxSize).coerceAtLeast(0))
        val end = (start + maxSize).coerceAtMost(queue.size)
        return queue.subList(start, end)
    }

    private fun songToJson(s: Song): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("title", s.title)
        put("artistId", s.artistId)
        put("artistName", s.artistName)
        put("albumId", s.albumId)
        put("albumName", s.albumName)
        put("language", s.language)
        put("genre", s.genre)
        put("mood", s.mood)
        put("releaseYear", s.releaseYear)
        put("durationSec", s.durationSec)
        put("coverUrl", s.coverUrl)
        put("audioUrl", s.audioUrl)
        put("playCount", s.playCount)
        put("lyricsSnippet", s.lyricsSnippet)
        put("createdBy", s.createdBy)
    }

    private fun jsonToSong(obj: JSONObject): Song? {
        val id = obj.optString("id").ifBlank { return null }
        val audio = obj.optString("audioUrl").trim()
        if (audio.isBlank()) return null
        return Song(
            id = id,
            title = obj.optString("title"),
            artistId = obj.optString("artistId"),
            artistName = obj.optString("artistName"),
            albumId = obj.optString("albumId"),
            albumName = obj.optString("albumName"),
            language = obj.optString("language", "Telugu"),
            genre = obj.optString("genre", "Cinema"),
            mood = obj.optString("mood", "Trending"),
            releaseYear = obj.optLong("releaseYear", 2025L),
            durationSec = obj.optLong("durationSec", 210L),
            coverUrl = obj.optString("coverUrl"),
            audioUrl = audio,
            playCount = obj.optLong("playCount", 0L),
            published = true,
            lyricsSnippet = obj.optString("lyricsSnippet"),
            createdBy = obj.optString("createdBy", "saavn")
        )
    }

    companion object {
        const val PREFS_NAME = "tuneai_resume_storage"
        const val KEY_RESUME_STATE = "resume_state"
        const val KEY_RECENTLY_PLAYED = "recently_played_songs"
        const val MAX_SAVED_QUEUE_SIZE = 120
        const val MAX_RECENTLY_PLAYED = 10
    }
}
