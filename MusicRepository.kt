package com.example.local

import android.content.Context
import com.example.model.Playlist
import com.example.model.Song
import com.example.model.SongReport
import com.example.model.UserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class MusicRepository(context: Context) {
    private val dao: TuneDao = TuneDatabase.getInstance(context.applicationContext).tuneDao()

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        dao.observeUser(userId).map { it?.toModel() }

    suspend fun updateUserLists(
        userId: String,
        displayName: String? = null,
        likedSongIds: List<String>? = null,
        followedArtistIds: List<String>? = null,
        downloadedSongIds: List<String>? = null,
        recentlyPlayedIds: List<String>? = null,
        plan: String? = null,
        skipsRemaining: Long? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val current = dao.getUserById(userId)
                ?: return@withContext Result.failure(IllegalStateException("Account not found"))
            val updated = current.copy(
                displayName = displayName?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: current.displayName,
                likedSongIds = likedSongIds?.take(200) ?: current.likedSongIds,
                followedArtistIds = followedArtistIds?.take(50) ?: current.followedArtistIds,
                downloadedSongIds = downloadedSongIds?.take(200) ?: current.downloadedSongIds,
                recentlyPlayedIds = recentlyPlayedIds?.take(50) ?: current.recentlyPlayedIds,
                plan = plan ?: current.plan,
                skipsRemaining = skipsRemaining?.coerceIn(0L, 9999L) ?: current.skipsRemaining,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateUser(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePlaylists(userId: String): Flow<List<Playlist>> =
        dao.observePlaylistsForUser(userId).map { list -> list.map { it.toModel() } }

    suspend fun createPlaylist(
        userId: String,
        title: String,
        description: String,
        coverUrl: String,
        songIds: List<String>,
        aiGenerated: Boolean,
        moodTag: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val id = "pl_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val now = System.currentTimeMillis()
            val entity = PlaylistEntity(
                id = id,
                userId = userId,
                title = title.trim().ifBlank { "Untitled Mix" }.take(100),
                description = description.trim().take(400),
                coverUrl = coverUrl.take(500),
                songIds = songIds.distinct().take(100),
                aiGenerated = aiGenerated,
                moodTag = moodTag?.trim()?.take(60) ?: "",
                shareCode = "r4music-${UUID.randomUUID().toString().take(8)}",
                createdAt = now,
                updatedAt = now
            )
            dao.insertPlaylist(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePlaylist(
        userId: String,
        playlistId: String,
        title: String,
        description: String,
        songIds: List<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getPlaylistById(playlistId)
                ?: return@withContext Result.failure(IllegalStateException("Playlist not found"))
            if (existing.userId != userId) {
                return@withContext Result.failure(IllegalAccessException("Cannot modify another user's playlist"))
            }
            dao.updatePlaylist(
                existing.copy(
                    title = title.trim().ifBlank { "Untitled Mix" }.take(100),
                    description = description.trim().take(400),
                    songIds = songIds.distinct().take(100),
                    updatedAt = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(userId: String, playlistId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deletePlaylist(userId, playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cacheSong(song: Song): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getSongById(song.id)
            val now = System.currentTimeMillis()
            val entity = SongEntity(
                id = song.id,
                title = song.title,
                artistId = song.artistId,
                artistName = song.artistName,
                albumId = song.albumId,
                albumName = song.albumName,
                language = song.language,
                genre = song.genre,
                mood = song.mood,
                releaseYear = song.releaseYear,
                durationSec = song.durationSec,
                coverUrl = song.coverUrl,
                audioUrl = song.audioUrl,
                playCount = maxOf(song.playCount, existing?.playCount ?: 0L),
                published = song.published,
                aiStory = song.aiStory,
                lyricsSnippet = song.lyricsSnippet,
                createdBy = song.createdBy,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            dao.insertSong(entity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePublishedSongs(): Flow<List<Song>> =
        dao.observePublishedSongs().map { list -> list.map { it.toModel() } }

    suspend fun publishAdminSong(
        userId: String,
        title: String,
        artistName: String,
        albumName: String,
        language: String,
        genre: String,
        mood: String,
        releaseYear: Long,
        durationSec: Long,
        coverUrl: String,
        audioUrl: String,
        aiStory: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val id = "song_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val safeLang = if (language in listOf("Telugu", "Hindi", "English", "Tamil")) language else "English"
            val artistId = "art_" + artistName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(24).ifBlank { "custom" }
            val albumId = "alb_" + albumName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(24).ifBlank { "single" }
            val now = System.currentTimeMillis()
            val entity = SongEntity(
                id = id,
                title = title.trim().take(120),
                artistId = artistId,
                artistName = artistName.trim().take(100),
                albumId = albumId,
                albumName = albumName.trim().ifBlank { "Single" }.take(120),
                language = safeLang,
                genre = genre.trim().ifBlank { "Pop" }.take(60),
                mood = mood.trim().ifBlank { "Chill" }.take(60),
                releaseYear = releaseYear.coerceIn(1950L, 2035L),
                durationSec = durationSec.coerceIn(10L, 3600L),
                coverUrl = coverUrl.trim().take(500),
                audioUrl = audioUrl.trim().ifBlank { "tuneai://synth/custom_$id" }.take(500),
                playCount = 1L,
                published = true,
                aiStory = aiStory?.trim()?.take(600) ?: "",
                lyricsSnippet = "",
                createdBy = userId,
                createdAt = now,
                updatedAt = now
            )
            dao.insertSong(entity)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAdminSong(songId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.deleteSong(songId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun incrementSongPlayCount(songId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.incrementSongPlayCount(songId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeReports(userId: String, isAdmin: Boolean): Flow<List<SongReport>> =
        (if (isAdmin) dao.observeAllReports() else dao.observeUserReports(userId))
            .map { list -> list.map { it.toModel() } }

    suspend fun submitReport(userId: String, songId: String, songTitle: String, reason: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val safeReason = reason.trim()
                require(safeReason.length >= 3) { "Please provide at least 3 characters." }
                val now = System.currentTimeMillis()
                dao.insertReport(
                    ReportEntity(
                        id = "rep_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                        userId = userId,
                        songId = songId.take(128),
                        songTitle = songTitle.take(120),
                        reason = safeReason.take(400),
                        status = "OPEN",
                        createdAt = now,
                        updatedAt = now
                    )
                )
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun resolveReport(reportId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            dao.resolveReport(reportId, System.currentTimeMillis())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> =
        dao.observeAllUsers().map { list -> list.map { it.toModel() } }
}
