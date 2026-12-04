package com.example.network

import android.text.Html
import android.util.Base64
import android.util.Log
import com.example.model.Album
import com.example.model.Artist
import com.example.model.Song
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

private const val TAG = "JioSaavnWebApi"
private const val SAAVN_DES_KEY = "38346591"

/**
 * Direct JioSaavn backend fallback (https://www.jiosaavn.com/api.php) used when
 * community wrappers (saavn.dev / saavn.sumit.co / corsproxy.io) are unreachable or rate-limited.
 * Decrypts official encrypted_media_url into full-song 320kbps MP4 streams (>120s).
 */
object JioSaavnWebApi {
    private const val API_PHP = "https://www.jiosaavn.com/api.php"
    private const val MIN_FULL_SONG_DURATION_SEC = 120L

    fun searchSongs(
        client: OkHttpClient,
        query: String,
        limit: Int = 30,
        defaultLanguage: String = "Telugu",
        page: Int = 1
    ): List<Song> {
        val safePage = page.coerceAtLeast(1)
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "$API_PHP?__call=search.getResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&q=$encoded&p=$safePage&n=$limit"
        val root = getJson(client, url)
        val results = root.optJSONArray("results") ?: return emptyList()
        return parseSongs(results, defaultLanguage)
    }

    fun fetchSongById(client: OkHttpClient, songId: String, defaultLanguage: String = "Telugu"): Song? {
        val encoded = URLEncoder.encode(songId.trim(), "UTF-8")
        val url = "$API_PHP?__call=song.getDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&pids=$encoded"
        val root = getJson(client, url)
        val songsArr = root.optJSONArray("songs")
        if (songsArr != null) {
            return parseSongs(songsArr, defaultLanguage).firstOrNull()
        }
        val songObj = root.optJSONObject(songId) ?: return null
        return parseSongs(JSONArray().put(songObj), defaultLanguage).firstOrNull()
    }

    fun searchAlbums(client: OkHttpClient, query: String, limit: Int = 20): List<Album> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url = "$API_PHP?__call=search.getAlbumResults&_format=json&_marker=0&api_version=4&ctx=web6dot0&q=$encoded&p=1&n=$limit"
        val root = getJson(client, url)
        val results = root.optJSONArray("results") ?: return emptyList()
        val albums = mutableListOf<Album>()
        for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val title = decodeHtmlCompat(obj.optString("title")).ifBlank { continue }
            val image = upgradeImageUrl(obj.optString("image"))
            val moreInfo = obj.optJSONObject("more_info")
            val year = obj.optString("year").toIntOrNull() ?: 2025
            val language = obj.optString("language").ifBlank { "Telugu" }.replaceFirstChar { it.uppercase() }
            val primaryArtist = moreInfo?.optJSONObject("artistMap")?.optJSONArray("primary_artists")?.optJSONObject(0)
            val artistId = primaryArtist?.optString("id").orEmpty().ifBlank { "art_${id.take(8)}" }
            val artistName = decodeHtmlCompat(primaryArtist?.optString("name").orEmpty()).ifBlank {
                decodeHtmlCompat(obj.optString("subtitle")).ifBlank { "Various Artists" }
            }
            albums += Album(
                id = id,
                title = title,
                artistId = artistId,
                artistName = artistName,
                coverUrl = image,
                releaseYear = year,
                language = language,
                genre = "New Release"
            )
        }
        return albums
    }

    fun fetchAlbumSongs(client: OkHttpClient, albumId: String): List<Song> {
        val encoded = URLEncoder.encode(albumId.trim(), "UTF-8")
        val url = "$API_PHP?__call=content.getAlbumDetails&_format=json&_marker=0&api_version=4&ctx=web6dot0&albumid=$encoded"
        val root = getJson(client, url)
        val list = root.optJSONArray("list") ?: return emptyList()
        return parseSongs(list, "Telugu")
    }

    fun extractArtistsFromSongs(songs: List<Song>): List<Artist> {
        return songs.distinctBy { it.artistId }.take(20).map { song ->
            Artist(
                id = song.artistId,
                name = song.artistName,
                bio = "Streaming full tracks in ${song.language} on R4music.",
                photoUrl = song.coverUrl,
                primaryLanguage = song.language,
                genres = listOf(song.genre, "Cinema & Private"),
                monthlyListeners = if (song.playCount > 0L) formatListeners(song.playCount) else "Popular"
            )
        }
    }

    internal fun parseSongs(array: JSONArray, defaultLanguage: String): List<Song> {
        val songs = mutableListOf<Song>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { continue }
            val title = decodeHtmlCompat(obj.optString("title")).ifBlank { continue }
            val moreInfo = obj.optJSONObject("more_info") ?: continue

            val durationSec = moreInfo.optString("duration").trim().toLongOrNull()
                ?: moreInfo.optLong("duration", 0L).takeIf { it > 0L }
                ?: continue
            if (durationSec <= MIN_FULL_SONG_DURATION_SEC) {
                log("Skipping short track '$title' (${durationSec}s <= 120s)")
                continue
            }

            val encryptedUrl = moreInfo.optString("encrypted_media_url").trim()
            if (encryptedUrl.isBlank()) continue
            val is320 = moreInfo.optString("320kbps").equals("true", ignoreCase = true)
            val audioUrl = decryptMediaUrl(encryptedUrl, prefer320 = is320)
            if (audioUrl.isBlank()) continue

            val coverUrl = upgradeImageUrl(obj.optString("image"))
            val primaryArtist = moreInfo.optJSONObject("artistMap")?.optJSONArray("primary_artists")?.optJSONObject(0)
            val artistId = primaryArtist?.optString("id").orEmpty().ifBlank { "art_${id.take(8)}" }
            val artistName = decodeHtmlCompat(primaryArtist?.optString("name").orEmpty())
                .ifBlank { decodeHtmlCompat(obj.optString("subtitle")).substringBefore(" - ").ifBlank { "Unknown Artist" } }

            val albumId = moreInfo.optString("album_id").ifBlank { "alb_${id.take(8)}" }
            val albumName = decodeHtmlCompat(moreInfo.optString("album")).ifBlank { "Single" }
            val language = obj.optString("language").ifBlank { defaultLanguage }.replaceFirstChar { it.uppercase() }
            val year = obj.optString("year").toLongOrNull() ?: 2025L
            val playCount = obj.optString("play_count").toLongOrNull() ?: obj.optLong("play_count", 0L)
            val label = decodeHtmlCompat(moreInfo.optString("label"))

            songs += Song(
                id = id,
                title = title,
                artistId = artistId,
                artistName = artistName,
                albumId = albumId,
                albumName = albumName,
                language = language,
                genre = "$language Cinema",
                mood = inferMood(title, albumName),
                releaseYear = year,
                durationSec = durationSec,
                coverUrl = coverUrl,
                audioUrl = audioUrl,
                playCount = playCount,
                published = true,
                aiStory = "",
                lyricsSnippet = if (label.isNotBlank()) "Label: $label" else "",
                createdBy = "saavn"
            )
        }
        return songs
    }

    internal fun decryptMediaUrl(encryptedMediaUrl: String, prefer320: Boolean = true): String {
        return try {
            val decodedBytes = Base64.decode(encryptedMediaUrl.trim(), Base64.DEFAULT)
            val keySpec = SecretKeySpec(SAAVN_DES_KEY.toByteArray(Charsets.UTF_8), "DES")
            val cipher = Cipher.getInstance("DES/ECB/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, keySpec)
            val plainUrl = String(cipher.doFinal(decodedBytes), Charsets.UTF_8).trim()
            val upgraded = when {
                prefer320 && plainUrl.contains("_96.mp4") -> plainUrl.replace("_96.mp4", "_320.mp4")
                prefer320 && plainUrl.contains("_160.mp4") -> plainUrl.replace("_160.mp4", "_320.mp4")
                plainUrl.contains("_96.mp4") -> plainUrl.replace("_96.mp4", "_160.mp4")
                else -> plainUrl
            }
            upgraded.replace("http://", "https://")
        } catch (e: Exception) {
            log("Failed to decrypt media URL: ${e.message}")
            ""
        }
    }

    private fun upgradeImageUrl(url: String): String {
        return url.trim()
            .replace("http://", "https://")
            .replace("-150x150.", "-500x500.")
            .replace("-50x50.", "-500x500.")
    }

    private fun getJson(client: OkHttpClient, url: String): JSONObject {
        log("GET $url")
        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 Chrome/124.0.0.0 Mobile Safari/537.36")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            log("HTTP ${resp.code} from $url | body[0..280]=${body.take(280)}")
            if (!resp.isSuccessful) throw IllegalStateException("JioSaavn HTTP ${resp.code}")
            if (body.isBlank()) throw IllegalStateException("Empty JioSaavn response")
            return JSONObject(body)
        }
    }

    private fun inferMood(title: String, albumName: String): String {
        val combined = "$title $albumName".lowercase()
        return when {
            "love" in combined || "prema" in combined || "ishq" in combined -> "Romantic"
            "party" in combined || "mass" in combined || "beat" in combined || "dance" in combined -> "Party"
            "sad" in combined || "dard" in combined || "breakup" in combined -> "Sad"
            "chill" in combined || "night" in combined || "rain" in combined -> "Chill"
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
                .trim()
        }
    }

    private fun log(msg: String) {
        try {
            Log.d(TAG, msg)
        } catch (_: Throwable) {
        }
        println("[$TAG] $msg")
    }
}
