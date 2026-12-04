package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.local.MegaPlaylistLocalCache
import com.example.model.MegaPlaylistsCatalog
import com.example.model.Song
import com.example.network.SaavnApiClient
import kotlinx.coroutines.runBlocking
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
class MegaPlaylistEndlessTest {

    @Test
    fun `catalog defines strictly 4 mega playlists with no year-wise playlists`() {
        val all = MegaPlaylistsCatalog.ALL
        assertEquals(4, all.size)
        assertEquals(
            listOf(
                "Telugu All Time Hits",
                "Hindi All Time Hits",
                "Tamil All Time Hits",
                "English All Time Hits"
            ),
            all.map { it.title }
        )
        all.forEach { spec ->
            assertFalse(spec.title.contains("2000s"))
            assertFalse(spec.title.contains("2010s"))
            assertFalse(spec.title.contains("2020s"))
            assertTrue(spec.queries.size >= 5)
        }
        assertTrue(
            MegaPlaylistsCatalog.TELUGU.queries.take(5) == listOf(
                "telugu hits",
                "telugu super hits",
                "telugu melody hits",
                "telugu mass hits",
                "telugu old hits"
            )
        )
    }

    @Test
    fun `mega playlist local cache deduplicates by id and saves without login`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cache = MegaPlaylistLocalCache(context)

        val songs = listOf(
            Song(
                id = "t_1",
                title = "Song 1",
                artistName = "Artist 1",
                language = "Telugu",
                durationSec = 240L,
                audioUrl = "https://aac.saavncdn.com/test/song1_320.mp4"
            ),
            Song(
                id = "t_1",
                title = "Song 1 Duplicate",
                artistName = "Artist 1",
                language = "Telugu",
                durationSec = 240L,
                audioUrl = "https://aac.saavncdn.com/test/song1_320.mp4"
            ),
            Song(
                id = "t_2",
                title = "Song 2",
                artistName = "Artist 2",
                language = "Telugu",
                durationSec = 265L,
                audioUrl = "https://aac.saavncdn.com/test/song2_320.mp4"
            )
        )

        cache.savePlaylist(MegaPlaylistsCatalog.TELUGU.id, songs, nextCursorIndex = 2)
        val loaded = cache.loadPlaylist(MegaPlaylistsCatalog.TELUGU.id)
        assertNotNull(loaded)
        assertEquals(2, loaded!!.songs.size)
        assertEquals(2, loaded.nextCursorIndex)
        assertTrue(loaded.songs.all { it.durationSec > 120L && it.audioUrl.isNotBlank() })
    }

    @Test
    fun `fetchMegaPlaylistBatch loads batch 1 and advances endless page 2 without duplicate IDs`() = runBlocking {
        val batch1 = SaavnApiClient.fetchMegaPlaylistBatch(
            spec = MegaPlaylistsCatalog.TELUGU,
            startCursorIndex = 0,
            existingIds = emptySet(),
            targetBatchSize = 50
        ).getOrThrow()

        assertTrue("Expected Telugu Mega Playlist batch 1 to load songs", batch1.newSongs.isNotEmpty())
        assertTrue(
            "All songs must be full >120s tracks",
            batch1.newSongs.all { it.durationSec > 120L && it.audioUrl.isNotBlank() }
        )

        val ids1 = batch1.newSongs.mapTo(HashSet()) { it.id }
        assertEquals("Batch 1 must have unique song IDs", batch1.newSongs.size, ids1.size)

        val batch2 = SaavnApiClient.fetchMegaPlaylistBatch(
            spec = MegaPlaylistsCatalog.TELUGU,
            startCursorIndex = batch1.nextCursorIndex,
            existingIds = ids1,
            targetBatchSize = 50
        ).getOrThrow()

        assertTrue("Expected endless batch 2 to load additional unique songs", batch2.newSongs.isNotEmpty())
        assertTrue(
            "Batch 2 must not repeat any song ID from Batch 1",
            batch2.newSongs.none { it.id in ids1 }
        )
    }
}
