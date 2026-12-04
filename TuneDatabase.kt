package com.example.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import com.example.model.Playlist
import com.example.model.Song
import com.example.model.SongReport
import com.example.model.UserProfile
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

@Entity(
    tableName = "users",
    indices = [Index(value = ["usernameNormalized"], unique = true)]
)
data class UserEntity(
    @PrimaryKey val userId: String,
    val username: String,
    val usernameNormalized: String,
    val displayName: String,
    val passwordHash: String,
    val passwordSalt: String,
    val isAdmin: Boolean = false,
    val avatarUrl: String = "",
    val plan: String = "FREE",
    val skipsRemaining: Long = 6L,
    val likedSongIds: List<String> = emptyList(),
    val followedArtistIds: List<String> = emptyList(),
    val downloadedSongIds: List<String> = emptyList(),
    val recentlyPlayedIds: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toModel(): UserProfile = UserProfile(
        id = userId,
        userId = userId,
        username = username,
        displayName = displayName,
        isAdmin = isAdmin,
        avatarUrl = avatarUrl,
        likedSongIds = likedSongIds,
        followedArtistIds = followedArtistIds,
        downloadedSongIds = downloadedSongIds,
        recentlyPlayedIds = recentlyPlayedIds,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val description: String,
    val coverUrl: String,
    val songIds: List<String>,
    val aiGenerated: Boolean,
    val moodTag: String = "",
    val shareCode: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toModel(): Playlist = Playlist(
        id = id,
        userId = userId,
        title = title,
        description = description,
        coverUrl = coverUrl,
        songIds = songIds,
        aiGenerated = aiGenerated,
        moodTag = moodTag,
        shareCode = shareCode,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumName: String,
    val language: String,
    val genre: String,
    val mood: String,
    val releaseYear: Long,
    val durationSec: Long,
    val coverUrl: String,
    val audioUrl: String,
    val playCount: Long,
    val published: Boolean,
    val aiStory: String,
    val lyricsSnippet: String,
    val createdBy: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toModel(): Song = Song(
        id = id,
        title = title,
        artistId = artistId,
        artistName = artistName,
        albumId = albumId,
        albumName = albumName,
        language = language,
        genre = genre,
        mood = mood,
        releaseYear = releaseYear,
        durationSec = durationSec,
        coverUrl = coverUrl,
        audioUrl = audioUrl,
        playCount = playCount,
        published = published,
        aiStory = aiStory,
        lyricsSnippet = lyricsSnippet,
        createdBy = createdBy,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(tableName = "reports")
data class ReportEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val songId: String,
    val songTitle: String,
    val reason: String,
    val status: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toModel(): SongReport = SongReport(
        id = id,
        userId = userId,
        songId = songId,
        songTitle = songTitle,
        reason = reason,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

class TuneConverters {
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        val arr = JSONArray()
        list.orEmpty().forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(value)
            List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotEmpty() }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

@Dao
interface TuneDao {
    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observeUser(userId: String): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserEntity?

    @Query("SELECT * FROM users WHERE usernameNormalized = :usernameNormalized LIMIT 1")
    suspend fun getUserByUsername(usernameNormalized: String): UserEntity?

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Query("SELECT * FROM users ORDER BY createdAt DESC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity)

    @Update
    suspend fun updateUser(user: UserEntity)

    @Query("SELECT * FROM playlists WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observePlaylistsForUser(userId: String): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: String): PlaylistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity)

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId AND userId = :userId")
    suspend fun deletePlaylist(userId: String, playlistId: String)

    @Query("SELECT * FROM songs WHERE published = 1 ORDER BY createdAt DESC")
    fun observePublishedSongs(): Flow<List<SongEntity>>

    @Query("SELECT * FROM songs WHERE id = :songId LIMIT 1")
    suspend fun getSongById(songId: String): SongEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongEntity)

    @Query("UPDATE songs SET playCount = playCount + 1, updatedAt = :updatedAt WHERE id = :songId")
    suspend fun incrementSongPlayCount(songId: String, updatedAt: Long)

    @Query("DELETE FROM songs WHERE id = :songId")
    suspend fun deleteSong(songId: String)

    @Query("SELECT * FROM reports ORDER BY createdAt DESC")
    fun observeAllReports(): Flow<List<ReportEntity>>

    @Query("SELECT * FROM reports WHERE userId = :userId ORDER BY createdAt DESC")
    fun observeUserReports(userId: String): Flow<List<ReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: ReportEntity)

    @Query("UPDATE reports SET status = 'RESOLVED', updatedAt = :updatedAt WHERE id = :reportId")
    suspend fun resolveReport(reportId: String, updatedAt: Long)
}

@Database(
    entities = [UserEntity::class, PlaylistEntity::class, SongEntity::class, ReportEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(TuneConverters::class)
abstract class TuneDatabase : RoomDatabase() {
    abstract fun tuneDao(): TuneDao

    companion object {
        @Volatile
        private var INSTANCE: TuneDatabase? = null

        fun getInstance(context: Context): TuneDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TuneDatabase::class.java,
                    "tuneai_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
