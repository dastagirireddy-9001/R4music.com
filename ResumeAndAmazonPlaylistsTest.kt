package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.local.ResumeStateStorage
import com.example.model.AmazonPlaylistsCatalog
import com.example.model.AudioEnhancerSettings
import com.example.model.ResumePlaybackState
import com.example.model.Song
import com.example.model.SoundMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ResumeAndAmazonPlaylistsTest {

    @Test
    fun `resume state saves under resume_state key with exact time playlist and queue`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = ResumeStateStorage(context)

        val queue = (1..5).map { i ->
            Song(
                id = "song_$i",
                title = "Track $i",
                artistName = "Artist $i",
                albumName = "Album $i",
                language = "Telugu",
                durationSec = 270L,
                coverUrl = "https://img.example/$i.jpg",
                audioUrl = "https://aac.saavncdn.com/test/track_${i}_320.mp4"
            )
        }

        val saved = ResumePlaybackState(
            lastSongId = "song_3",
            lastSongTitle = "Track 3",
            lastSongArtist = "Artist 3",
            lastSongCoverUrl = "https://img.example/3.jpg",
            lastPlaylistId = AmazonPlaylistsCatalog.ULTRA_HD_TOLLYWOOD.id,
            lastPlaylistName = "Ultra HD Tollywood",
            currentTimeSec = 135L, // 2:15
            durationSec = 270L,    // 4:30
            isPlaying = true,
            currentIndex = 2,
            queue = queue
        )

        storage.saveResumeState(saved, syncCommit = true)

        // Verify raw key name is "resume_state"
        val prefs = context.getSharedPreferences(ResumeStateStorage.PREFS_NAME, Context.MODE_PRIVATE)
        assertTrue(prefs.contains(ResumeStateStorage.KEY_RESUME_STATE))
        assertEquals("resume_state", ResumeStateStorage.KEY_RESUME_STATE)

        // Verify fresh instance restores exact song, timestamp, playlist, and queue index
        val restored = ResumeStateStorage(context).loadResumeState()
        assertNotNull(restored)
        assertEquals("song_3", restored!!.lastSongId)
        assertEquals("Track 3", restored.lastSongTitle)
        assertEquals(AmazonPlaylistsCatalog.ULTRA_HD_TOLLYWOOD.id, restored.lastPlaylistId)
        assertEquals("Ultra HD Tollywood", restored.lastPlaylistName)
        assertEquals(135L, restored.currentTimeSec)
        assertEquals(270L, restored.durationSec)
        assertEquals(true, restored.isPlaying)
        assertEquals(2, restored.currentIndex)
        assertEquals(5, restored.queue.size)
        assertEquals("song_3", restored.queue[restored.currentIndex].id)

        // Overwriting resume_state with a new song replaces previous state
        val overwritten = saved.copy(
            lastSongId = "song_5",
            lastSongTitle = "Track 5",
            currentTimeSec = 12L,
            currentIndex = 4
        )
        storage.saveResumeState(overwritten, syncCommit = true)
        val afterOverwrite = ResumeStateStorage(context).loadResumeState()
        assertEquals("song_5", afterOverwrite!!.lastSongId)
        assertEquals(12L, afterOverwrite.currentTimeSec)
        assertEquals(4, afterOverwrite.currentIndex)
    }

    @Test
    fun `recently played storage keeps last 10 unique songs`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val storage = ResumeStateStorage(context)

        val songs = (1..14).map { i ->
            Song(
                id = "recent_$i",
                title = "Recent $i",
                artistName = "Singer $i",
                durationSec = 220L,
                audioUrl = "https://aac.saavncdn.com/test/r_${i}_320.mp4"
            )
        }
        storage.saveRecentlyPlayed(songs)
        val loaded = ResumeStateStorage(context).loadRecentlyPlayed()
        assertEquals(10, loaded.size)
        assertEquals("recent_1", loaded.first().id)
        assertEquals("recent_10", loaded.last().id)
    }

    @Test
    fun `amazon music home sections merge year-wise playlists into unified All Playlists`() {
        val sections = AmazonPlaylistsCatalog.HOME_SECTIONS
        assertEquals("All Playlists", sections.first().title)
        assertEquals(
            listOf(
                "Telugu All Time Hits",
                "Hindi All Time Hits",
                "Tamil All Time Hits",
                "Thaman S Dance Mix",
                "DSP Dance Mix",
                "Retro Hits: Telugu",
                "Tollywood House Party"
            ),
            sections.first().playlistIds.map { AmazonPlaylistsCatalog.findSpecById(it)!!.title }
        )

        // Verify required primary Saavn queries
        assertEquals("tollywood hits anirudh", AmazonPlaylistsCatalog.ULTRA_HD_TOLLYWOOD.queries.first())
        assertEquals("thaman dance hits", AmazonPlaylistsCatalog.THAMAN_DANCE_MIX.queries.first())
        assertEquals("dsp dance hits", AmazonPlaylistsCatalog.DSP_DANCE_MIX.queries.first())
        assertEquals("telugu retro sad spb", AmazonPlaylistsCatalog.RETRO_TELUGU_HITS.queries.first())
        assertEquals("hindi fresh hits", AmazonPlaylistsCatalog.FRESH_HINDI.queries.first())
        assertEquals("tollywood party hits", AmazonPlaylistsCatalog.TOLLYWOOD_HOUSE_PARTY.queries.first())

        // Verify Parangha Balanced Sound is ON by default
        val defaults = AudioEnhancerSettings()
        assertTrue(defaults.enhanceEnabled)
        assertEquals(SoundMode.BALANCED, defaults.soundMode)
    }
}
