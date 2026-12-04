package com.example.local

import android.content.Context
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

data class ManagedUserRecord(
    val id: String,
    val name: String,
    val encodedPassword: String = "",
    val device: String,
    val lastActiveMs: Long,
    val isLocked: Boolean = false,
    val isOnline: Boolean = true,
    val songsPlayed: Long = 0L
)

data class AdminControlState(
    val users: List<ManagedUserRecord> = emptyList(),
    val appLocked: Boolean = false,
    val broadcastMessage: String = "",
    val totalSongsPlayed: Long = 0L,
    val loggedInUserId: String? = null,
    val loggedInUserName: String = ""
) {
    val isLoggedIn: Boolean
        get() = !loggedInUserId.isNullOrBlank() && loggedInUserName.isNotBlank()

    val currentUser: ManagedUserRecord?
        get() = loggedInUserId?.let { id -> users.find { it.id == id } }

    val isCurrentUserLocked: Boolean
        get() = currentUser?.isLocked == true

    val isCurrentUserBlocked: Boolean
        get() = appLocked || isCurrentUserLocked

    val totalUsersCount: Int
        get() = users.size

    val onlineUsersCount: Int
        get() = users.count { user ->
            !user.isLocked && (user.isOnline || (System.currentTimeMillis() - user.lastActiveMs) < 15 * 60_000L)
        }

    val lockedUsersCount: Int
        get() = users.count { it.isLocked }
}

sealed interface UserAuthOutcome {
    data class Success(val user: ManagedUserRecord, val message: String) : UserAuthOutcome
    data class Error(val message: String, val isLockedError: Boolean = false) : UserAuthOutcome
}

/**
 * Persistent local storage backing R4music User Login (Name + Password) and the separate Admin Panel:
 * - Persists registered user accounts, logged-in session (survives app close/refresh until Logout),
 *   individual Lock/Unlock statuses, global App Lock, Broadcast Message, Total Songs Played,
 *   and salted SHA-256 admin password hash.
 * - Uses synchronous commit() on auth/lock/unlock/password/appLock changes so state strictly
 *   survives app close, restart, or process death.
 */
class AdminControlStorage private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadInitialState())
    val state: StateFlow<AdminControlState> = _state.asStateFlow()

    init {
        ensureAdminPasswordInitialized()
        ensureLocalObfuscationKey()
    }

    private fun ensureAdminPasswordInitialized() {
        val existingHash = prefs.getString(KEY_ADMIN_PASS_HASH, null)
        val existingSalt = prefs.getString(KEY_ADMIN_PASS_SALT, null)
        if (existingHash.isNullOrBlank() || existingSalt.isNullOrBlank()) {
            val salt = generateSaltHex()
            val hash = sha256Hex("$salt:$DEFAULT_ADMIN_PASSWORD")
            prefs.edit()
                .putString(KEY_ADMIN_PASS_SALT, salt)
                .putString(KEY_ADMIN_PASS_HASH, hash)
                .commit()
        }
    }

    private fun ensureLocalObfuscationKey(): String {
        val existing = prefs.getString(KEY_LOCAL_MASK, null)
        if (!existing.isNullOrBlank()) return existing
        val generated = generateSaltHex()
        prefs.edit().putString(KEY_LOCAL_MASK, generated).commit()
        return generated
    }

    private fun loadInitialState(): AdminControlState {
        val appLocked = prefs.getBoolean(KEY_APP_LOCKED, false)
        val broadcast = prefs.getString(KEY_BROADCAST_MSG, "").orEmpty()
        val totalPlayed = prefs.getLong(KEY_TOTAL_SONGS_PLAYED, 0L)
        val savedSessionId = prefs.getString(KEY_LOGGED_IN_USER_ID, null)?.takeIf { it.isNotBlank() }

        val usersJson = prefs.getString(KEY_USERS_JSON, null)
        val parsedUsers = parseUsersJson(usersJson)

        val activeUser = savedSessionId?.let { id -> parsedUsers.find { it.id == id } }
        return AdminControlState(
            users = parsedUsers,
            appLocked = appLocked,
            broadcastMessage = broadcast,
            totalSongsPlayed = totalPlayed,
            loggedInUserId = activeUser?.id,
            loggedInUserName = activeUser?.name.orEmpty()
        )
    }

    // ---- SEPARATE ADMIN AUTH ----

    fun verifyAdminLogin(username: String, password: String): Boolean {
        ensureAdminPasswordInitialized()
        val cleanUser = username.trim()
        if (!cleanUser.equals(ADMIN_USERNAME, ignoreCase = false)) {
            return false
        }
        val salt = prefs.getString(KEY_ADMIN_PASS_SALT, "").orEmpty()
        val storedHash = prefs.getString(KEY_ADMIN_PASS_HASH, "").orEmpty()
        if (salt.isBlank() || storedHash.isBlank()) return false
        val candidateHash = sha256Hex("$salt:$password")
        return constantTimeEquals(storedHash, candidateHash)
    }

    fun changeAdminPassword(oldPassword: String, newPassword: String): Result<Unit> {
        if (!verifyAdminLogin(ADMIN_USERNAME, oldPassword)) {
            return Result.failure(IllegalArgumentException("Current admin password is incorrect"))
        }
        val trimmedNew = newPassword.trim()
        if (trimmedNew.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters"))
        }
        val newSalt = generateSaltHex()
        val newHash = sha256Hex("$newSalt:$trimmedNew")
        prefs.edit()
            .putString(KEY_ADMIN_PASS_SALT, newSalt)
            .putString(KEY_ADMIN_PASS_HASH, newHash)
            .commit()
        return Result.success(Unit)
    }

    /**
     * Decodes a user's stored password strictly for the authenticated Admin Dashboard so Admin
     * can assist users who forgot their password.
     */
    fun revealUserPasswordForAdmin(record: ManagedUserRecord): String {
        if (record.encodedPassword.isBlank()) return "••••••"
        return decodeUserPassword(record.encodedPassword)
    }

    // ---- USER AUTH (ONLY NAME + PASSWORD) ----

    fun signUpUser(rawName: String, rawPassword: String): UserAuthOutcome {
        val cleanName = rawName.trim().take(36)
        val cleanPassword = rawPassword.trim().take(64)
        if (cleanName.isBlank() || cleanPassword.isBlank()) {
            return UserAuthOutcome.Error("Please Enter Name & Password")
        }
        if (cleanName.equals(ADMIN_USERNAME, ignoreCase = true)) {
            return UserAuthOutcome.Error("This name is reserved. Please choose another name.")
        }

        val current = _state.value
        val existing = current.users.find { it.name.equals(cleanName, ignoreCase = true) }
        if (existing != null) {
            if (existing.isLocked) {
                return UserAuthOutcome.Error("Your Account Is Locked By Admin", isLockedError = true)
            }
            return UserAuthOutcome.Error("Account already exists. Tap LOGIN to continue.")
        }

        val now = System.currentTimeMillis()
        val newUser = ManagedUserRecord(
            id = "usr_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            encodedPassword = encodeUserPassword(cleanPassword),
            device = currentDeviceLabel(),
            lastActiveMs = now,
            isLocked = false,
            isOnline = true,
            songsPlayed = 0L
        )
        val updatedList = listOf(newUser) + current.users
        persistUsersAndSession(updatedList, newUser.id, syncCommit = true)
        _state.value = current.copy(
            users = updatedList,
            loggedInUserId = newUser.id,
            loggedInUserName = newUser.name
        )
        return UserAuthOutcome.Success(newUser, "Account Created")
    }

    fun loginUser(rawName: String, rawPassword: String): UserAuthOutcome {
        val cleanName = rawName.trim().take(36)
        val cleanPassword = rawPassword.trim().take(64)
        if (cleanName.isBlank() || cleanPassword.isBlank()) {
            return UserAuthOutcome.Error("Please Enter Name & Password")
        }

        val current = _state.value
        val existing = current.users.find { it.name.equals(cleanName, ignoreCase = true) }
            ?: return UserAuthOutcome.Error("Account not found. Tap Create Account / Signup.")

        val storedPassword = decodeUserPassword(existing.encodedPassword)
        if (storedPassword != cleanPassword) {
            return UserAuthOutcome.Error("Wrong Password, Try Again")
        }

        if (existing.isLocked) {
            return UserAuthOutcome.Error("Your Account Is Locked By Admin", isLockedError = true)
        }

        val now = System.currentTimeMillis()
        val updatedUser = existing.copy(
            device = currentDeviceLabel(),
            lastActiveMs = now,
            isOnline = true
        )
        val updatedList = current.users.map { if (it.id == updatedUser.id) updatedUser else it }
        persistUsersAndSession(updatedList, updatedUser.id, syncCommit = true)
        _state.value = current.copy(
            users = updatedList,
            loggedInUserId = updatedUser.id,
            loggedInUserName = updatedUser.name
        )
        return UserAuthOutcome.Success(updatedUser, "Welcome back, ${updatedUser.name}")
    }

    fun logoutUser() {
        val current = _state.value
        val activeId = current.loggedInUserId
        val updatedList = current.users.map { user ->
            if (user.id == activeId) {
                user.copy(isOnline = false, lastActiveMs = System.currentTimeMillis())
            } else user
        }
        persistUsersAndSession(updatedList, null, syncCommit = true)
        _state.value = current.copy(
            users = updatedList,
            loggedInUserId = null,
            loggedInUserName = ""
        )
    }

    fun updateCurrentUserDisplayName(newName: String) {
        val cleanName = newName.trim().take(36)
        val activeId = _state.value.loggedInUserId ?: return
        if (cleanName.isBlank()) return
        val current = _state.value
        val now = System.currentTimeMillis()
        val updatedList = current.users.map { user ->
            if (user.id == activeId) {
                user.copy(name = cleanName, lastActiveMs = now)
            } else user
        }
        persistUsers(updatedList, syncCommit = true)
        _state.value = current.copy(
            users = updatedList,
            loggedInUserName = cleanName
        )
    }

    fun touchCurrentUserActive() {
        val current = _state.value
        val activeId = current.loggedInUserId ?: return
        val now = System.currentTimeMillis()
        val updatedList = current.users.map { user ->
            if (user.id == activeId) {
                user.copy(
                    device = currentDeviceLabel(),
                    lastActiveMs = now,
                    isOnline = !user.isLocked
                )
            } else user
        }
        persistUsers(updatedList, syncCommit = false)
        _state.value = current.copy(users = updatedList)
    }

    fun markCurrentUserOffline() {
        val current = _state.value
        val activeId = current.loggedInUserId ?: return
        val updatedList = current.users.map { user ->
            if (user.id == activeId) {
                user.copy(isOnline = false, lastActiveMs = System.currentTimeMillis())
            } else user
        }
        persistUsers(updatedList, syncCommit = true)
        _state.value = current.copy(users = updatedList)
    }

    fun recordSongPlayed() {
        val current = _state.value
        val newTotal = current.totalSongsPlayed + 1L
        val now = System.currentTimeMillis()
        val activeId = current.loggedInUserId
        val updatedList = current.users.map { user ->
            if (user.id == activeId) {
                user.copy(
                    songsPlayed = user.songsPlayed + 1L,
                    lastActiveMs = now,
                    isOnline = !user.isLocked
                )
            } else user
        }
        prefs.edit()
            .putLong(KEY_TOTAL_SONGS_PLAYED, newTotal)
            .putString(KEY_USERS_JSON, encodeUsersJson(updatedList))
            .apply()
        _state.value = current.copy(
            users = updatedList,
            totalSongsPlayed = newTotal
        )
    }

    // ---- ADMIN ACTIONS ----

    fun lockUser(userId: String) {
        val current = _state.value
        val updatedList = current.users.map { user ->
            if (user.id == userId) {
                user.copy(isLocked = true, isOnline = false)
            } else user
        }
        persistUsers(updatedList, syncCommit = true)
        _state.value = current.copy(users = updatedList)
    }

    fun unlockUser(userId: String) {
        val current = _state.value
        val now = System.currentTimeMillis()
        val updatedList = current.users.map { user ->
            if (user.id == userId) {
                user.copy(
                    isLocked = false,
                    lastActiveMs = now,
                    isOnline = user.id == current.loggedInUserId
                )
            } else user
        }
        persistUsers(updatedList, syncCommit = true)
        _state.value = current.copy(users = updatedList)
    }

    fun setAppLocked(locked: Boolean) {
        prefs.edit().putBoolean(KEY_APP_LOCKED, locked).commit()
        _state.value = _state.value.copy(appLocked = locked)
    }

    fun setBroadcastMessage(message: String) {
        val clean = message.trim().take(180)
        prefs.edit().putString(KEY_BROADCAST_MSG, clean).commit()
        _state.value = _state.value.copy(broadcastMessage = clean)
    }

    private fun persistUsers(users: List<ManagedUserRecord>, syncCommit: Boolean) {
        val encoded = encodeUsersJson(users)
        val editor = prefs.edit().putString(KEY_USERS_JSON, encoded)
        if (syncCommit) editor.commit() else editor.apply()
    }

    private fun persistUsersAndSession(
        users: List<ManagedUserRecord>,
        sessionUserId: String?,
        syncCommit: Boolean
    ) {
        val encoded = encodeUsersJson(users)
        val editor = prefs.edit()
            .putString(KEY_USERS_JSON, encoded)
            .putString(KEY_LOGGED_IN_USER_ID, sessionUserId.orEmpty())
        if (syncCommit) editor.commit() else editor.apply()
    }

    private fun encodeUsersJson(users: List<ManagedUserRecord>): String {
        val arr = JSONArray()
        users.forEach { u ->
            arr.put(
                JSONObject().apply {
                    put("id", u.id)
                    put("name", u.name)
                    put("encodedPassword", u.encodedPassword)
                    put("device", u.device)
                    put("lastActiveMs", u.lastActiveMs)
                    put("isLocked", u.isLocked)
                    put("isOnline", u.isOnline)
                    put("songsPlayed", u.songsPlayed)
                }
            )
        }
        return arr.toString()
    }

    private fun parseUsersJson(raw: String?): List<ManagedUserRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val name = o.optString("name")
                    if (id.isNotBlank() && name.isNotBlank()) {
                        add(
                            ManagedUserRecord(
                                id = id,
                                name = name,
                                encodedPassword = o.optString("encodedPassword", ""),
                                device = o.optString("device", "Android Device"),
                                lastActiveMs = o.optLong("lastActiveMs", System.currentTimeMillis()),
                                isLocked = o.optBoolean("isLocked", false),
                                isOnline = o.optBoolean("isOnline", false),
                                songsPlayed = o.optLong("songsPlayed", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeUserPassword(plain: String): String {
        val keyBytes = ensureLocalObfuscationKey().toByteArray(Charsets.UTF_8)
        val inputBytes = plain.toByteArray(Charsets.UTF_8)
        val out = ByteArray(inputBytes.size) { idx ->
            (inputBytes[idx].toInt() xor keyBytes[idx % keyBytes.size].toInt()).toByte()
        }
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decodeUserPassword(encoded: String): String {
        return runCatching {
            val keyBytes = ensureLocalObfuscationKey().toByteArray(Charsets.UTF_8)
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            val out = ByteArray(raw.size) { idx ->
                (raw[idx].toInt() xor keyBytes[idx % keyBytes.size].toInt()).toByte()
            }
            String(out, Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun currentDeviceLabel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return when {
            model.isBlank() -> "Android Device"
            manufacturer.isBlank() || model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "${manufacturer.replaceFirstChar { it.uppercase() }} $model"
        }
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    companion object {
        const val ADMIN_USERNAME = "admin.sunny"
        private const val DEFAULT_ADMIN_PASSWORD = "r4music.login"

        private const val PREFS_NAME = "r4music_admin_control"
        private const val KEY_USERS_JSON = "managed_users_json"
        private const val KEY_APP_LOCKED = "app_locked"
        private const val KEY_BROADCAST_MSG = "broadcast_message"
        private const val KEY_TOTAL_SONGS_PLAYED = "total_songs_played"
        private const val KEY_LOGGED_IN_USER_ID = "logged_in_user_id"
        private const val KEY_ADMIN_PASS_SALT = "admin_pass_salt"
        private const val KEY_ADMIN_PASS_HASH = "admin_pass_hash"
        private const val KEY_LOCAL_MASK = "local_mask_seed"

        @Volatile
        private var instance: AdminControlStorage? = null

        fun getInstance(context: Context): AdminControlStorage {
            return instance ?: synchronized(this) {
                instance ?: AdminControlStorage(context.applicationContext).also { instance = it }
            }
        }
    }
}
