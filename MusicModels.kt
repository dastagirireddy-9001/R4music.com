package com.example.model

data class Song(
    val id: String = "",
    val title: String = "",
    val artistId: String = "",
    val artistName: String = "",
    val albumId: String = "",
    val albumName: String = "",
    val language: String = "English",
    val genre: String = "Pop",
    val mood: String = "Chill",
    val releaseYear: Long = 2025L,
    val durationSec: Long = 210L,
    val coverUrl: String = "",
    val audioUrl: String = "",
    val playCount: Long = 0L,
    val published: Boolean = true,
    val aiStory: String = "",
    val lyricsSnippet: String = "",
    val createdBy: String = "seed",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class Artist(
    val id: String,
    val name: String,
    val bio: String,
    val photoUrl: String,
    val primaryLanguage: String,
    val genres: List<String>,
    val monthlyListeners: String
)

data class Album(
    val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val coverUrl: String,
    val releaseYear: Int,
    val language: String,
    val genre: String
)

data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "Listener",
    val isAdmin: Boolean = false,
    val avatarUrl: String = "",
    val likedSongIds: List<String> = emptyList(),
    val followedArtistIds: List<String> = emptyList(),
    val downloadedSongIds: List<String> = emptyList(),
    val recentlyPlayedIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class Playlist(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val coverUrl: String = "",
    val songIds: List<String> = emptyList(),
    val aiGenerated: Boolean = false,
    val moodTag: String = "",
    val shareCode: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

data class SongReport(
    val id: String = "",
    val userId: String = "",
    val songId: String = "",
    val songTitle: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class SoundMode(
    val label: String,
    val bassDb: Float,
    val vocalsDb: Float,
    val instrumentsDb: Float,
    val summary: String
) {
    BALANCED(
        label = "Balanced",
        bassDb = 4.0f,
        vocalsDb = 5.0f,
        instrumentsDb = 3.0f,
        summary = "Vocals +5dB • Instruments +3dB • Bass +4dB"
    ),
    VOCAL_FOCUS(
        label = "Vocal Focus",
        bassDb = 2.0f,
        vocalsDb = 7.0f,
        instrumentsDb = 3.0f,
        summary = "Vocals +7dB • Bass +2dB • Lyrics Forward"
    ),
    BASS_FOCUS(
        label = "Bass Focus",
        bassDb = 6.0f,
        vocalsDb = 4.0f,
        instrumentsDb = 3.0f,
        summary = "Bass +6dB • Vocals +4dB • Tight Punch"
    )
}

enum class EqPreset(val label: String, val bandsDb: List<Float>) {
    BALANCED("Balanced Trim", listOf(0f, 0f, 0f, 0f, 0f)),
    VOCAL_BOOST("Vocal Trim", listOf(0f, -1f, 1f, 2f, 1f)),
    CLEAR_MUSIC("Instruments Trim", listOf(0f, 0f, 1f, 2f, 2f)),
    BASS_BOOST("Bass Trim", listOf(2f, 0f, 0f, 0f, 1f)),
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f))
}

data class AudioEnhancerSettings(
    val enhanceEnabled: Boolean = true,
    val soundMode: SoundMode = SoundMode.BALANCED,
    val vocalClarityEnabled: Boolean = true,
    val bassControlEnabled: Boolean = true,
    val mudRemoveEnabled: Boolean = true,
    val musicClarityEnabled: Boolean = true,
    val airEnabled: Boolean = true,
    val compressorEnabled: Boolean = true,
    val stereoWidenerEnabled: Boolean = true,
    val volumeNormalizerEnabled: Boolean = true,
    val preset: EqPreset = EqPreset.BALANCED,
    val eqBandsDb: List<Float> = EqPreset.BALANCED.bandsDb // Optional fine trim: 60Hz, 230Hz, 1kHz, 4kHz, 12kHz
)

data class PlayerUiState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = 0,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume: Float = 0.85f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val enhancer: AudioEnhancerSettings = AudioEnhancerSettings(),
    val errorMessage: String? = null
)

data class ResumePlaybackState(
    val lastSongId: String,
    val lastSongTitle: String,
    val lastSongArtist: String,
    val lastSongCoverUrl: String,
    val lastPlaylistId: String,
    val lastPlaylistName: String,
    val currentTimeSec: Long,
    val durationSec: Long,
    val isPlaying: Boolean,
    val currentIndex: Int,
    val queue: List<Song>,
    val savedAtMs: Long = System.currentTimeMillis()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MegaPlaylistSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val language: String,
    val queries: List<String>
)

data class MegaPlaylistState(
    val spec: MegaPlaylistSpec,
    val songs: List<Song> = emptyList(),
    val currentPage: Int = 0,
    val nextCursorIndex: Int = 0,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true
) {
    val coverUrl: String
        get() = songs.firstOrNull { it.coverUrl.isNotBlank() }?.coverUrl.orEmpty()
}

object MegaPlaylistsCatalog {
    val TELUGU = MegaPlaylistSpec(
        id = "mega_telugu_all_time",
        title = "Telugu All Time Hits",
        subtitle = "Best Telugu Songs Ever",
        language = "Telugu",
        queries = listOf(
            "telugu hits",
            "telugu super hits",
            "telugu melody hits",
            "telugu mass hits",
            "telugu old hits",
            "telugu blockbuster hits",
            "telugu evergreen songs",
            "telugu romantic hits",
            "telugu private hits",
            "latest telugu hits"
        )
    )

    val HINDI = MegaPlaylistSpec(
        id = "mega_hindi_all_time",
        title = "Hindi All Time Hits",
        subtitle = "Best Hindi Songs Ever",
        language = "Hindi",
        queries = listOf(
            "hindi hits",
            "hindi super hits",
            "hindi melody hits",
            "hindi party hits",
            "hindi old hits",
            "bollywood evergreen hits",
            "hindi romantic hits",
            "hindi 90s hits",
            "arijit singh hits",
            "latest hindi hits"
        )
    )

    val TAMIL = MegaPlaylistSpec(
        id = "mega_tamil_all_time",
        title = "Tamil All Time Hits",
        subtitle = "Best Tamil Songs Ever",
        language = "Tamil",
        queries = listOf(
            "tamil hits",
            "tamil super hits",
            "tamil melody hits",
            "tamil mass hits",
            "tamil old hits",
            "tamil evergreen hits",
            "tamil romantic hits",
            "anirudh tamil hits",
            "ilayaraja tamil hits",
            "latest tamil hits"
        )
    )

    val ENGLISH = MegaPlaylistSpec(
        id = "mega_english_all_time",
        title = "English All Time Hits",
        subtitle = "Best English Songs Ever",
        language = "English",
        queries = listOf(
            "english hits",
            "english super hits",
            "english pop hits",
            "english dance hits",
            "english old hits",
            "english top hits",
            "english chill hits",
            "english love songs",
            "english rock hits",
            "latest english hits"
        )
    )

    val ALL: List<MegaPlaylistSpec> = listOf(TELUGU, HINDI, TAMIL, ENGLISH)

    fun findById(id: String): MegaPlaylistSpec? = ALL.find { it.id == id }
}
