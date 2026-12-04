package com.example.local

import android.content.Context
import com.example.model.Song
import org.json.JSONArray
import org.json.JSONObject

/**
 * Local persistent storage (Android equivalent of localStorage, no login required)
 * for the 4 Endless Language Mega Playlists.
 */
class MegaPlaylistLocalCache(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class CachedPlaylistData(
        val songs: List<Song>,
        val nextCursorIndex: Int
    )

    fun savePlaylist(playlistId: String, songs: List<Song>, nextCursorIndex: Int) {
        val capped = songs.distinctBy { it.id }.take(500)
        val arr = JSONArray()
        capped.forEach { s ->
            arr.put(
                JSONObject().apply {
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
                }
            )
        }
        val root = JSONObject().apply {
            put("nextCursorIndex", nextCursorIndex)
            put("songs", arr)
        }
        prefs.edit().putString(KEY_PREFIX + playlistId, root.toString()).apply()
    }

    fun loadPlaylist(playlistId: String): CachedPlaylistData? {
        val raw = prefs.getString(KEY_PREFIX + playlistId, null) ?: return null
        return try {
            val root = JSONObject(raw)
            val cursor = root.optInt("nextCursorIndex", 0)
            val arr = root.optJSONArray("songs") ?: return null
            val allowLofi = playlistId == "amazon_ultra_hd_lofi"
            val list = mutableListOf<Song>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { continue }
                val duration = obj.optLong("durationSec", 0L)
                val audio = obj.optString("audioUrl").trim()
                val song = Song(
                    id = id,
                    title = obj.optString("title"),
                    artistId = obj.optString("artistId"),
                    artistName = obj.optString("artistName"),
                    albumId = obj.optString("albumId"),
                    albumName = obj.optString("albumName"),
                    language = obj.optString("language"),
                    genre = obj.optString("genre"),
                    mood = obj.optString("mood"),
                    releaseYear = obj.optLong("releaseYear", 2025L),
                    durationSec = duration,
                    coverUrl = obj.optString("coverUrl"),
                    audioUrl = audio,
                    playCount = obj.optLong("playCount", 0L),
                    published = true,
                    lyricsSnippet = obj.optString("lyricsSnippet"),
                    createdBy = "saavn"
                )
                if (!com.example.network.SaavnApiClient.isGoodMegaPlaylistSong(song, allowLofi = allowLofi)) continue
                list += song
            }
            val deduped = list.distinctBy { it.id }.distinctBy { com.example.network.SaavnApiClient.normalizedSongDedupKey(it) }
            if (deduped.isEmpty()) null else CachedPlaylistData(deduped, cursor)
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val PREFS_NAME = "tuneai_mega_playlists"
        private const val KEY_PREFIX = "mega_"
    }
}
