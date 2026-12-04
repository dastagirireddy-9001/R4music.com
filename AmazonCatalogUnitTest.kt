package com.example

import com.example.model.AmazonPlaylistsCatalog
import com.example.model.AudioEnhancerSettings
import com.example.model.MegaPlaylistsCatalog
import com.example.model.Song
import com.example.model.SoundMode
import com.example.network.SaavnApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmazonCatalogUnitTest {

    @Test
    fun yearWisePlaylistsMergedIntoUnifiedAllPlaylistsSection() {
        val sections = AmazonPlaylistsCatalog.HOME_SECTIONS
        assertEquals("All Playlists", sections.first().title)

        // All unified Mega Playlists in ONE "All Playlists" section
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

        // Zero year-wise playlists (80s, 90s, 2000s, 2010s, 2020s) anywhere in Home sections or specs
        val yearPattern = Regex("\\b(80s|90s|2000s|2010s|2020s)\\b", RegexOption.IGNORE_CASE)
        val allHomeSpecs = sections.flatMap { it.playlistIds }
            .distinct()
            .mapNotNull { AmazonPlaylistsCatalog.findSpecById(it) }
        allHomeSpecs.forEach { spec ->
            assertFalse(
                "Year-wise playlist should have been merged/deleted: ${spec.title}",
                yearPattern.containsMatchIn(spec.title)
            )
        }

        // Telugu All Time Hits uses multi-query merge
        assertEquals(
            listOf("telugu hits", "telugu super hits", "telugu melody hits", "telugu mass hits", "telugu old hits"),
            MegaPlaylistsCatalog.TELUGU.queries.take(5)
        )

        // Other playlists & Parangha Balanced Sound untouched
        assertEquals("Your 2026 Delivered", AmazonPlaylistsCatalog.YOUR_2026_DELIVERED.title)
        val defaults = AudioEnhancerSettings()
        assertTrue(defaults.enhanceEnabled)
        assertEquals(SoundMode.BALANCED, defaults.soundMode)
    }

    @Test
    fun goodSongsOnlyFilterRejectsShortRemixDjLofiSlowedAndLowBitrate() {
        val validHit = Song(
            id = "hit_1",
            title = "Butta Bomma",
            artistName = "Armaan Malik",
            albumName = "Ala Vaikunthapurramuloo",
            language = "Telugu",
            durationSec = 198L,
            audioUrl = "https://aac.saavncdn.com/test/buttabomma_320.mp4",
            playCount = 5_000_000L
        )
        assertTrue(SaavnApiClient.isGoodMegaPlaylistSong(validHit))

        // Duration <= 150s rejected
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(durationSec = 150L)))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(durationSec = 125L)))

        // Remix / DJ / LoFi / Slowed rejected
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(title = "Butta Bomma (DJ Remix)")))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(title = "Butta Bomma Remix")))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(title = "Butta Bomma Lofi")))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(title = "Butta Bomma Slowed + Reverb")))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(albumName = "Telugu DJ Hits")))

        // Non-320kbps lower bitrate rejected
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(audioUrl = "https://aac.saavncdn.com/test/buttabomma_160.mp4")))
        assertFalse(SaavnApiClient.isGoodMegaPlaylistSong(validHit.copy(audioUrl = "https://aac.saavncdn.com/test/buttabomma_96.mp4")))

        // Duplicate normalization catches same song from different albums
        val dupCopy = validHit.copy(id = "hit_2", title = "Butta Bomma (From Ala Vaikunthapurramuloo)")
        assertEquals(
            SaavnApiClient.normalizedSongDedupKey(validHit),
            SaavnApiClient.normalizedSongDedupKey(dupCopy)
        )
    }
}
