package com.example

import com.example.network.SaavnApiClient
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SaavnApiClientTest {

    @Test
    fun buildProxiedUrl_matchesRequiredEncoding() {
        val raw = "https://saavn.dev/api/search/songs?query=telugu%20hits"
        val proxied = SaavnApiClient.buildProxiedUrl(raw)
        assertEquals(
            "https://corsproxy.io/?url=https%3A%2F%2Fsaavn.dev%2Fapi%2Fsearch%2Fsongs%3Fquery%3Dtelugu%2520hits",
            proxied
        )

        val detailRaw = "https://saavn.dev/api/songs?id=abc123"
        assertEquals(
            "https://corsproxy.io/?url=https%3A%2F%2Fsaavn.dev%2Fapi%2Fsongs%3Fid%3Dabc123",
            SaavnApiClient.buildProxiedUrl(detailRaw)
        )
    }

    @Test
    fun extractAudioUrl_prioritizesIndex4Then3Then2Then1_andSkipsIndex0() {
        val fullArr = JSONArray().apply {
            put(JSONObject().put("quality", "12kbps").put("url", "https://aac.saavncdn.com/test_12.mp4"))
            put(JSONObject().put("quality", "48kbps").put("url", "https://aac.saavncdn.com/test_48.mp4"))
            put(JSONObject().put("quality", "96kbps").put("url", "https://aac.saavncdn.com/test_96.mp4"))
            put(JSONObject().put("quality", "160kbps").put("url", "https://aac.saavncdn.com/test_160.mp4"))
            put(JSONObject().put("quality", "320kbps").put("url", "https://aac.saavncdn.com/test_320.mp4"))
        }
        assertEquals("https://aac.saavncdn.com/test_320.mp4", SaavnApiClient.extractAudioUrl(fullArr))

        val fallback3Arr = JSONArray().apply {
            put(JSONObject().put("url", "https://aac.saavncdn.com/test_12.mp4"))
            put(JSONObject().put("url", "https://aac.saavncdn.com/test_48.mp4"))
            put(JSONObject().put("url", "https://aac.saavncdn.com/test_96.mp4"))
            put(JSONObject().put("url", "https://aac.saavncdn.com/test_160.mp4"))
        }
        assertEquals("https://aac.saavncdn.com/test_160.mp4", SaavnApiClient.extractAudioUrl(fallback3Arr))

        val onlyIndex0Arr = JSONArray().apply {
            put(JSONObject().put("url", "https://aac.saavncdn.com/test_12.mp4"))
        }
        assertEquals("", SaavnApiClient.extractAudioUrl(onlyIndex0Arr))
    }

    @Test
    fun parseSaavnSongArray_skipsSongsUnderOrEqual120s_keepsFullSongs() {
        val results = JSONArray().apply {
            // 39s preview-like duration -> MUST be skipped
            put(
                JSONObject()
                    .put("id", "short_39")
                    .put("name", "Short Preview Clip")
                    .put("duration", 39)
                    .put("downloadUrl", JSONArray().apply {
                        repeat(5) { idx -> put(JSONObject().put("url", "https://cdn.example/short_$idx.mp4")) }
                    })
            )
            // 120s boundary -> MUST be skipped (only > 120s allowed)
            put(
                JSONObject()
                    .put("id", "boundary_120")
                    .put("name", "Two Minute Track")
                    .put("duration", 120)
                    .put("downloadUrl", JSONArray().apply {
                        repeat(5) { idx -> put(JSONObject().put("url", "https://cdn.example/bound_$idx.mp4")) }
                    })
            )
            // 245s (4:05) full song -> MUST be kept with downloadUrl[4].url
            put(
                JSONObject()
                    .put("id", "pushpa_full")
                    .put("name", "Pushpa Pushpa")
                    .put("duration", 245)
                    .put("language", "telugu")
                    .put("artists", JSONObject().put("primary", JSONArray().put(JSONObject().put("id", "dsp").put("name", "Devi Sri Prasad"))))
                    .put("image", JSONArray().apply {
                        put(JSONObject().put("url", "https://img/50.jpg"))
                        put(JSONObject().put("url", "https://img/150.jpg"))
                        put(JSONObject().put("url", "https://img/500.jpg"))
                    })
                    .put("downloadUrl", JSONArray().apply {
                        put(JSONObject().put("url", "https://aac.saavncdn.com/p_12.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/p_48.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/p_96.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/p_160.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/p_320.mp4"))
                    })
            )
        }

        val parsed = SaavnApiClient.parseSaavnSongArray(results, "Telugu", artistsOut = null)
        assertEquals(1, parsed.size)
        val song = parsed.first().song
        assertEquals("pushpa_full", song.id)
        assertEquals(245L, song.durationSec)
        assertTrue(parsed.first().hasHighest320Url)
        assertEquals("https://aac.saavncdn.com/p_320.mp4", song.audioUrl)
        assertEquals("https://img/500.jpg", song.coverUrl)
    }

    @Test
    fun parseSongDetailsResponse_extracts320kbpsSongFromArrayData() {
        val detailJson = JSONObject().put(
            "data",
            JSONArray().put(
                JSONObject()
                    .put("id", "devara_1")
                    .put("name", "Chuttamalle")
                    .put("duration", 222)
                    .put("downloadUrl", JSONArray().apply {
                        put(JSONObject().put("url", "https://aac.saavncdn.com/d_12.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/d_48.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/d_96.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/d_160.mp4"))
                        put(JSONObject().put("url", "https://aac.saavncdn.com/d_320.mp4"))
                    })
            )
        )

        val song = SaavnApiClient.parseSongDetailsResponse(detailJson, "Telugu")
        assertNotNull(song)
        assertEquals("devara_1", song?.id)
        assertEquals(222L, song?.durationSec)
        assertEquals("https://aac.saavncdn.com/d_320.mp4", song?.audioUrl)
    }

    @Test
    fun liveSaavnSearch_pushpaAndDevaraTelugu_verifyWhenNetworkAvailable() = runBlocking {
        for (q in listOf("Pushpa telugu", "Devara telugu")) {
            val res = SaavnApiClient.searchSongs(q, limit = 10)
            if (res.isSuccess) {
                val songs = res.getOrThrow()
                assertTrue("Expected full songs for '$q'", songs.isNotEmpty())
                songs.forEach { s ->
                    assertTrue("Duration must be > 120s for ${s.title}", s.durationSec > 120L)
                    assertFalse("Audio URL must not be Deezer", s.audioUrl.contains("deezer", ignoreCase = true))
                    assertTrue("Audio URL must be non-blank", s.audioUrl.startsWith("http"))
                }
            } else {
                println("Live network unavailable in test sandbox for '$q': ${res.exceptionOrNull()?.message}")
            }
        }
    }
}
