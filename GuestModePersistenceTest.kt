package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.local.LocalAuthManager
import com.example.local.MusicRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GuestModePersistenceTest {

    @Test
    fun `fresh launch enters guest mode and persists likes and playlists without login`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authManager = LocalAuthManager(context)
        val repository = MusicRepository(context)

        // Fresh launch with no prior user should auto-provision persistent Guest Mode
        val firstSessionUser = authManager.ensureActiveOrGuestUser()
        assertEquals(LocalAuthManager.GUEST_USER_ID, firstSessionUser.userId)
        assertTrue(LocalAuthManager.isGuestUserId(firstSessionUser.userId))
        assertEquals(LocalAuthManager.GUEST_USER_ID, authManager.currentUserIdFlow.first())

        // Guest user can like songs and create playlists
        val likeResult = repository.updateUserLists(
            userId = firstSessionUser.userId,
            likedSongIds = listOf("song_pushpa_1", "song_devara_2")
        )
        assertTrue(likeResult.isSuccess)

        val playlistResult = repository.createPlaylist(
            userId = firstSessionUser.userId,
            title = "Guest Telugu Vibes",
            description = "Saved without login",
            coverUrl = "",
            songIds = listOf("song_pushpa_1"),
            aiGenerated = false
        )
        assertTrue(playlistResult.isSuccess)

        // Simulated reload/restart: ensureActiveOrGuestUser returns same guest and preserves data
        val reloadedAuthManager = LocalAuthManager(context)
        val reloadedUser = reloadedAuthManager.ensureActiveOrGuestUser()
        assertEquals(firstSessionUser.userId, reloadedUser.userId)
        assertEquals(listOf("song_pushpa_1", "song_devara_2"), reloadedUser.likedSongIds)

        val savedPlaylists = repository.observePlaylists(reloadedUser.userId).first()
        assertEquals(1, savedPlaylists.size)
        assertEquals("Guest Telugu Vibes", savedPlaylists.first().title)
    }

    @Test
    fun `optional signup persists session across reloads and signOut returns to guest mode`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val authManager = LocalAuthManager(context)

        // Start in guest mode
        val guest = authManager.ensureActiveOrGuestUser()
        assertTrue(LocalAuthManager.isGuestUserId(guest.userId))

        // Optional signup switches session to personal account
        val signUpResult = authManager.signUp(
            username = "telugu_fan_${System.currentTimeMillis() % 10000}",
            password = "password123",
            isAdminAccount = false
        )
        assertTrue(signUpResult.isSuccess)
        val signedInUser = signUpResult.getOrThrow()
        assertFalse(LocalAuthManager.isGuestUserId(signedInUser.userId))

        // Reload stays signed in automatically
        val reloadedUser = LocalAuthManager(context).ensureActiveOrGuestUser()
        assertEquals(signedInUser.userId, reloadedUser.userId)

        // Sign out returns to Guest Mode cleanly instead of null/login gate
        authManager.signOut()
        val afterSignOut = LocalAuthManager(context).ensureActiveOrGuestUser()
        assertEquals(LocalAuthManager.GUEST_USER_ID, afterSignOut.userId)
    }
}
