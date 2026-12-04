package com.example.local

import android.content.Context
import android.util.Base64
import com.example.data.ThemePreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class LocalAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val dao = TuneDatabase.getInstance(appContext).tuneDao()
    private val prefs = ThemePreferences(appContext)

    val currentUserIdFlow: Flow<String?> = prefs.currentUserId

    fun observeAllAccounts(): Flow<List<UserEntity>> =
        dao.observeAllUsers().map { users -> users.filterNot { isGuestUserId(it.userId) } }

    suspend fun getUser(userId: String): UserEntity? = withContext(Dispatchers.IO) {
        dao.getUserById(userId)
    }

    suspend fun ensureActiveOrGuestUser(): UserEntity = withContext(Dispatchers.IO) {
        val persistedId = prefs.currentUserId.first()
        if (!persistedId.isNullOrBlank()) {
            val existing = dao.getUserById(persistedId)
            if (existing != null) {
                return@withContext existing
            }
        }
        ensureGuestUser()
    }

    suspend fun ensureGuestUser(): UserEntity = withContext(Dispatchers.IO) {
        val existingGuest = dao.getUserById(GUEST_USER_ID)
        if (existingGuest != null) {
            prefs.setCurrentUserId(existingGuest.userId)
            return@withContext existingGuest
        }
        val now = System.currentTimeMillis()
        val guestEntity = UserEntity(
            userId = GUEST_USER_ID,
            username = "guest",
            usernameNormalized = GUEST_USERNAME_NORMALIZED,
            displayName = "Guest Listener",
            passwordHash = "",
            passwordSalt = "",
            isAdmin = false,
            plan = "FREE",
            skipsRemaining = 999L,
            createdAt = now,
            updatedAt = now
        )
        dao.insertUser(guestEntity)
        prefs.setCurrentUserId(guestEntity.userId)
        guestEntity
    }

    suspend fun signUp(
        username: String,
        password: String,
        isAdminAccount: Boolean
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim()
        val normalized = cleanUsername.lowercase()
        if (cleanUsername.length < 3 || cleanUsername.length > 30) {
            return@withContext Result.failure(IllegalArgumentException("Username must be 3 to 30 characters."))
        }
        if (!cleanUsername.matches(Regex("^[a-zA-Z0-9._\\- ]+$"))) {
            return@withContext Result.failure(IllegalArgumentException("Username may contain letters, numbers, spaces, dots, hyphens, or underscores."))
        }
        if (normalized == "guest" || normalized == GUEST_USERNAME_NORMALIZED) {
            return@withContext Result.failure(IllegalArgumentException("\"guest\" is reserved for Guest Mode. Please choose another username."))
        }
        if (password.length < 6) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
        }
        if (dao.getUserByUsername(normalized) != null) {
            return@withContext Result.failure(IllegalStateException("Username \"$cleanUsername\" is already taken. Try logging in instead."))
        }

        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPassword(password, salt)
        val now = System.currentTimeMillis()
        val nonGuestCount = dao.getUserCount() - if (dao.getUserById(GUEST_USER_ID) != null) 1 else 0
        val entity = UserEntity(
            userId = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            username = cleanUsername,
            usernameNormalized = normalized,
            displayName = cleanUsername,
            passwordHash = Base64.encodeToString(hash, Base64.NO_WRAP),
            passwordSalt = Base64.encodeToString(salt, Base64.NO_WRAP),
            isAdmin = isAdminAccount || nonGuestCount <= 0,
            plan = "FREE",
            skipsRemaining = 999L,
            createdAt = now,
            updatedAt = now
        )
        dao.insertUser(entity)
        prefs.setCurrentUserId(entity.userId)
        Result.success(entity)
    }

    suspend fun login(username: String, password: String): Result<UserEntity> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim()
        if (cleanUsername.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter both username and password."))
        }
        val existing = dao.getUserByUsername(cleanUsername.lowercase())
            ?.takeUnless { isGuestUserId(it.userId) }
            ?: return@withContext Result.failure(IllegalArgumentException("No account found for \"$cleanUsername\". Please sign up first."))

        val salt = Base64.decode(existing.passwordSalt, Base64.NO_WRAP)
        val expectedHash = Base64.decode(existing.passwordHash, Base64.NO_WRAP)
        val actualHash = hashPassword(password, salt)
        if (!MessageDigest.isEqual(expectedHash, actualHash)) {
            return@withContext Result.failure(IllegalArgumentException("Incorrect password for \"$cleanUsername\"."))
        }

        prefs.setCurrentUserId(existing.userId)
        Result.success(existing)
    }

    suspend fun signOut() {
        ensureGuestUser()
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    companion object {
        const val GUEST_USER_ID = "guest_123"
        private const val GUEST_USERNAME_NORMALIZED = "__guest_123__"

        fun isGuestUserId(userId: String): Boolean = userId.startsWith("guest_")
    }
}
