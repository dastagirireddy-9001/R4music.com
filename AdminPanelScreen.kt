package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.local.AdminControlState
import com.example.local.ManagedUserRecord
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.R4MusicLogo
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassBorder
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RedGlassBorder
import com.example.ui.theme.RedGlassFill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class UserFilterMode(val label: String) {
    ALL("All Users"),
    ACTIVE("Active"),
    LOCKED("Locked")
}

@Composable
fun AdminPanelScreen(
    adminControlState: AdminControlState,
    isAdminAuthenticated: Boolean,
    onAdminLoginSuccess: () -> Unit,
    onAdminLogout: () -> Unit,
    onVerifyAdminLogin: (String, String) -> Boolean,
    onLockUser: (String) -> Unit,
    onUnlockUser: (String) -> Unit,
    onRevealUserPassword: (ManagedUserRecord) -> String,
    onToggleAppLock: (Boolean) -> Unit,
    onSetBroadcastMessage: (String) -> Unit,
    onChangeAdminPassword: (String, String) -> Result<Unit>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    if (!isAdminAuthenticated) {
        AdminLoginView(
            onVerifyAdminLogin = onVerifyAdminLogin,
            onLoginSuccess = onAdminLoginSuccess,
            onBack = onBack
        )
    } else {
        AdminDashboardView(
            state = adminControlState,
            onLogout = onAdminLogout,
            onLockUser = onLockUser,
            onUnlockUser = onUnlockUser,
            onRevealUserPassword = onRevealUserPassword,
            onToggleAppLock = onToggleAppLock,
            onSetBroadcastMessage = onSetBroadcastMessage,
            onChangeAdminPassword = onChangeAdminPassword
        )
    }
}

@Composable
private fun AdminLoginView(
    onVerifyAdminLogin: (String, String) -> Boolean,
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit
) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var invalidError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val sequence = listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)
            sequence.forEach { target ->
                shakeOffset.animateTo(target, tween(45))
            }
        }
    }

    fun attemptLogin() {
        if (onVerifyAdminLogin(username, password)) {
            invalidError = false
            onLoginSuccess()
        } else {
            invalidError = true
            shakeTrigger += 1
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = GlassBorder,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = ArtistLightBlue,
        cursorColor = NeonGreen,
        focusedContainerColor = GlassFillSubtle,
        unfocusedContainerColor = GlassFillSubtle
    )

    GlassBackdrop(modifier = Modifier.testTag("admin_login_screen")) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            BlueGlassCircleButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                buttonSize = 48.dp,
                iconSize = 22.dp,
                tint = TextWhite,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .testTag("admin_login_back")
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 64.dp)
                    .widthIn(max = 440.dp)
                    .align(Alignment.Center)
            ) {
                R4MusicLogo(
                    compact = false,
                    showTagline = true,
                    badgeSize = 56.dp,
                    titleFontSize = 30.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(BlueGlassFill)
                        .border(1.dp, BlueGlassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "ADMIN PORTAL • /admin",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Admin Sign In",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )

                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it.take(40)
                                invalidError = false
                            },
                            label = { Text("Admin Username") },
                            leadingIcon = { Icon(Icons.Filled.Person, null, tint = PrimaryBlue) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_username_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it.take(64)
                                invalidError = false
                            },
                            label = { Text("Admin Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, null, tint = PrimaryBlue) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password",
                                        tint = ArtistLightBlue
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { attemptLogin() }),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_password_input")
                        )

                        if (invalidError) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RedGlassFill)
                                    .border(1.dp, RedGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("admin_invalid_login_error")
                            ) {
                                Icon(Icons.Filled.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Invalid Admin Login",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                            }
                        }

                        GradientPillButton(
                            onClick = { attemptLogin() },
                            height = 52.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_login_submit_button")
                        ) {
                            Text(
                                text = "OPEN ADMIN DASHBOARD",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextOnNeon
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminDashboardView(
    state: AdminControlState,
    onLogout: () -> Unit,
    onLockUser: (String) -> Unit,
    onUnlockUser: (String) -> Unit,
    onRevealUserPassword: (ManagedUserRecord) -> String,
    onToggleAppLock: (Boolean) -> Unit,
    onSetBroadcastMessage: (String) -> Unit,
    onChangeAdminPassword: (String, String) -> Result<Unit>
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(UserFilterMode.ALL) }
    var broadcastInput by remember(state.broadcastMessage) { mutableStateOf(state.broadcastMessage) }
    var revealedPasswordIds by remember { mutableStateOf(setOf<String>()) }

    var showChangePassword by remember { mutableStateOf(false) }
    var oldPassInput by remember { mutableStateOf("") }
    var newPassInput by remember { mutableStateOf("") }
    var passwordFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val filteredUsers = remember(state.users, searchQuery, filterMode) {
        val clean = searchQuery.trim()
        state.users.filter { user ->
            val matchesSearch = clean.isBlank() ||
                user.name.contains(clean, ignoreCase = true) ||
                user.device.contains(clean, ignoreCase = true)
            val matchesFilter = when (filterMode) {
                UserFilterMode.ALL -> true
                UserFilterMode.ACTIVE -> !user.isLocked
                UserFilterMode.LOCKED -> user.isLocked
            }
            matchesSearch && matchesFilter
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonGreen,
        unfocusedBorderColor = GlassBorder,
        focusedTextColor = TextWhite,
        unfocusedTextColor = TextWhite,
        focusedLabelColor = NeonGreen,
        unfocusedLabelColor = ArtistLightBlue,
        cursorColor = NeonGreen,
        focusedContainerColor = GlassFillSubtle,
        unfocusedContainerColor = GlassFillSubtle
    )

    GlassBackdrop(modifier = Modifier.testTag("admin_dashboard_screen")) {
        LazyColumn(
            contentPadding = PaddingValues(top = 16.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Glass Admin Header
            item(key = "admin_header") {
                GlassCard(
                    cornerRadius = 20.dp,
                    isActive = true,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "R4MUSIC ADMIN PANEL",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonGreen
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Welcome, Sunny - Admin",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("admin_welcome_title")
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RedGlassFill)
                                .border(1.2.dp, RedGlassBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onLogout)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Admin Logout",
                                tint = ErrorRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Logout",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                        }
                    }
                }
            }

            // App Lock ON / OFF Glass Toggle
            item(key = "admin_app_lock_toggle") {
                val isAppLocked = state.appLocked
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("admin_app_lock_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (isAppLocked) RedGlassFill else GreenGlassFill)
                                    .border(
                                        1.2.dp,
                                        if (isAppLocked) RedGlassBorder else GreenGlassBorder,
                                        CircleShape
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isAppLocked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                    contentDescription = "App Lock status",
                                    tint = if (isAppLocked) ErrorRed else NeonGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isAppLocked) "App Lock: ON" else "App Lock: OFF",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAppLocked) ErrorRed else TextWhite
                                )
                                Text(
                                    text = if (isAppLocked) {
                                        "All users see \"R4music Is Locked By Admin, Try Later\""
                                    } else {
                                        "Unlocked users can listen normally"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArtistLightBlue
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = isAppLocked,
                            onCheckedChange = onToggleAppLock,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = TextWhite,
                                checkedTrackColor = ErrorRed,
                                uncheckedThumbColor = NeonGreen,
                                uncheckedTrackColor = GlassFill
                            ),
                            modifier = Modifier.testTag("admin_app_lock_switch")
                        )
                    }
                }
            }

            // 4 Glass Stat Cards
            item(key = "admin_stats_grid") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdminStatCard(
                            label = "Total Users",
                            value = "${state.totalUsersCount}",
                            icon = Icons.Filled.People,
                            accent = PrimaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "Online Now",
                            value = "${state.onlineUsersCount}",
                            icon = Icons.Filled.RadioButtonChecked,
                            accent = NeonGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdminStatCard(
                            label = "Locked Users",
                            value = "${state.lockedUsersCount}",
                            icon = Icons.Filled.Lock,
                            accent = ErrorRed,
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "Total Songs Played",
                            value = "${state.totalSongsPlayed}",
                            icon = Icons.Filled.MusicNote,
                            accent = PrimaryBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Broadcast Message Glass Card
            item(key = "admin_broadcast_card") {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Campaign, null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Broadcast Message (All Users)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite
                            )
                        }

                        OutlinedTextField(
                            value = broadcastInput,
                            onValueChange = { broadcastInput = it.take(180) },
                            label = { Text("Banner message") },
                            placeholder = { Text("e.g. New Songs Added!", color = TextMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_broadcast_input")
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GradientPillButton(
                                onClick = { onSetBroadcastMessage(broadcastInput) },
                                height = 48.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_send_broadcast_button")
                            ) {
                                Text("Send Banner", color = TextOnNeon, fontWeight = FontWeight.Bold)
                            }
                            GlassPillButton(
                                onClick = {
                                    broadcastInput = ""
                                    onSetBroadcastMessage("")
                                },
                                height = 48.dp,
                                modifier = Modifier.testTag("admin_clear_broadcast_button")
                            ) {
                                Text("Clear", color = TextWhite, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Users Directory Header + Glass Search + Glass Filter Chips
            item(key = "admin_users_controls") {
                val chipColors = FilterChipDefaults.filterChipColors(
                    containerColor = GlassFill,
                    labelColor = ArtistLightBlue,
                    selectedContainerColor = BlueGlassFill,
                    selectedLabelColor = NeonGreen
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Users Management (${filteredUsers.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it.take(40) },
                        label = { Text("Search user by name") },
                        leadingIcon = { Icon(Icons.Filled.Search, null, tint = PrimaryBlue) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear", tint = ArtistLightBlue)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_user_search_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UserFilterMode.entries.forEach { mode ->
                            val selected = filterMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { filterMode = mode },
                                colors = chipColors,
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GlassBorder,
                                    selectedBorderColor = NeonGreen
                                ),
                                label = { Text(mode.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.testTag("admin_filter_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredUsers.isEmpty()) {
                item(key = "admin_no_users") {
                    GlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = if (state.users.isEmpty()) {
                                "No registered users yet. When users sign up with Name + Password, they will appear here."
                            } else {
                                "No users matched your search or filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredUsers,
                    key = { _, user -> "admin_user_${user.id}" }
                ) { idx, user ->
                    val isPasswordVisible = user.id in revealedPasswordIds
                    val decodedPassword = remember(user.id, user.encodedPassword, isPasswordVisible) {
                        if (isPasswordVisible) onRevealUserPassword(user) else "••••••••"
                    }

                    AdminManagedUserRow(
                        index = idx + 1,
                        user = user,
                        passwordDisplay = decodedPassword,
                        isPasswordVisible = isPasswordVisible,
                        onTogglePasswordVisibility = {
                            revealedPasswordIds = if (isPasswordVisible) {
                                revealedPasswordIds - user.id
                            } else {
                                revealedPasswordIds + user.id
                            }
                        },
                        onLock = { onLockUser(user.id) },
                        onUnlock = { onUnlockUser(user.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Change Admin Password Glass Section
            item(key = "admin_change_password") {
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showChangePassword = !showChangePassword }
                                .padding(vertical = 4.dp)
                                .testTag("admin_change_password_toggle")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Key, null, tint = PrimaryBlue, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Change Admin Password",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextWhite
                                )
                            }
                            Text(
                                text = if (showChangePassword) "Hide" else "Edit",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = NeonGreen
                            )
                        }

                        if (showChangePassword) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = oldPassInput,
                                    onValueChange = {
                                        oldPassInput = it.take(64)
                                        passwordFeedback = null
                                    },
                                    label = { Text("Old Password") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_old_password_input")
                                )
                                OutlinedTextField(
                                    value = newPassInput,
                                    onValueChange = {
                                        newPassInput = it.take(64)
                                        passwordFeedback = null
                                    },
                                    label = { Text("New Password (min 6 chars)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_new_password_input")
                                )

                                passwordFeedback?.let { (isOk, msg) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOk) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (isOk) NeonGreen else ErrorRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isOk) NeonGreen else ErrorRed
                                        )
                                    }
                                }

                                GradientPillButton(
                                    onClick = {
                                        val res = onChangeAdminPassword(oldPassInput, newPassInput)
                                        res.onSuccess {
                                            oldPassInput = ""
                                            newPassInput = ""
                                            passwordFeedback = true to "Admin password saved!"
                                        }.onFailure { err ->
                                            passwordFeedback = false to (err.message ?: "Password update failed")
                                        }
                                    },
                                    height = 48.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_save_password_button")
                                ) {
                                    Text("Save New Password", color = TextOnNeon, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "admin_footer") {
                R4MusicFooter(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
private fun AdminStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ArtistLightBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = TextWhite
            )
        }
    }
}

@Composable
private fun AdminManagedUserRow(
    index: Int,
    user: ManagedUserRecord,
    passwordDisplay: String,
    isPasswordVisible: Boolean,
    onTogglePasswordVisibility: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusColor = if (user.isLocked) ErrorRed else NeonGreen
    val statusBg = if (user.isLocked) RedGlassFill else GreenGlassFill
    val statusBorder = if (user.isLocked) RedGlassBorder else GreenGlassBorder
    val statusLabel = if (user.isLocked) "Locked" else "Active"

    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_user_row_${user.id}")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BlueGlassFill)
                            .border(1.dp, BlueGlassBorder, CircleShape)
                    ) {
                        Text(
                            text = "$index",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhoneAndroid,
                                contentDescription = null,
                                tint = ArtistLightBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${user.device} • ${formatLastActive(user.lastActiveMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArtistLightBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Active Neon Green Dot / Locked Red Dot Glass Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(statusBg)
                        .border(1.dp, statusBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = statusColor
                    )
                }
            }

            // Admin-Only Password Glass Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassFillSubtle)
                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Password:",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArtistLightBlue
                    )
                    Text(
                        text = passwordDisplay,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isPasswordVisible) NeonGreen else TextWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("admin_user_password_${user.id}")
                    )
                }

                IconButton(
                    onClick = onTogglePasswordVisibility,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("admin_reveal_password_${user.id}")
                ) {
                    Icon(
                        imageVector = if (isPasswordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (isPasswordVisible) "Hide user password" else "View user password",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // LOCK = Red Glass | UNLOCK = Neon Green Glass
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (!user.isLocked) RedGlassFill else GlassFillSubtle)
                        .border(
                            1.3.dp,
                            if (!user.isLocked) RedGlassBorder else GlassBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = !user.isLocked, onClick = onLock)
                        .testTag("admin_lock_user_${user.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Lock ${user.name}",
                            tint = if (!user.isLocked) ErrorRed else TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "LOCK",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (!user.isLocked) TextWhite else TextMuted
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (user.isLocked) GreenGlassFill else GlassFillSubtle)
                        .border(
                            1.3.dp,
                            if (user.isLocked) GreenGlassBorder else GlassBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable(enabled = user.isLocked, onClick = onUnlock)
                        .testTag("admin_unlock_user_${user.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockOpen,
                            contentDescription = "Unlock ${user.name}",
                            tint = if (user.isLocked) NeonGreen else TextMuted,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "UNLOCK",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (user.isLocked) NeonGreen else TextMuted
                        )
                    }
                }
            }
        }
    }
}

private fun formatLastActive(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        else -> SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }
}
