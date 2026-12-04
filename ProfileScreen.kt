package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.local.LocalAuthManager
import com.example.model.UserProfile
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassBorder
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurfaceSolid
import com.example.ui.theme.GreenGlassBorder
import com.example.ui.theme.GreenGlassFill
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RedGlassBorder
import com.example.ui.theme.RedGlassFill
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite

@Composable
fun ProfileScreen(
    profile: UserProfile,
    playlistCount: Int,
    isDarkTheme: Boolean,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onUpdateUsername: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isGuest = LocalAuthManager.isGuestUserId(profile.userId) || profile.username == "guest"
    var showEditUsername by remember { mutableStateOf(false) }
    var editedUsername by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 190.dp, top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                BlueGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    buttonSize = 48.dp,
                    iconSize = 22.dp,
                    tint = TextWhite
                )
                Text(
                    "Profile & Settings",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = TextWhite
                )
            }
        }

        item {
            GlassCard(
                cornerRadius = 20.dp,
                isActive = true,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BlueGlassFill,
                        modifier = Modifier
                            .size(62.dp)
                            .border(1.5.dp, BlueGlassBorder, CircleShape)
                    ) {
                        if (profile.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = profile.avatarUrl,
                                contentDescription = profile.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = profile.displayName.firstOrNull()?.uppercase() ?: "R",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = NeonGreen
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = TextWhite,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = {
                                    editedUsername = profile.displayName
                                    showEditUsername = true
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("edit_username_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit username",
                                    tint = PrimaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "@${profile.username.ifBlank { profile.userId }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArtistLightBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(GreenGlassFill)
                                .border(1.dp, GreenGlassBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "R4MUSIC • 320KBPS",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = NeonGreen
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                ProfileStat("Liked", "${profile.likedSongIds.size}", Modifier.weight(1f))
                ProfileStat("Playlists", "$playlistCount", Modifier.weight(1f))
                ProfileStat("Following", "${profile.followedArtistIds.size}", Modifier.weight(1f))
            }
        }

        item {
            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isGuest) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sign in to manage your R4music account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArtistLightBlue
                            )
                            GradientPillButton(
                                onClick = onOpenAuth,
                                height = 48.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_login_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, tint = TextOnNeon)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Log In / Sign Up",
                                    color = TextOnNeon,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(RedGlassFill)
                                .border(1.2.dp, RedGlassBorder, RoundedCornerShape(16.dp))
                                .clickable(onClick = onSignOut)
                                .testTag("sign_out_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = ErrorRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Sign Out", color = TextWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        item(key = "profile_r4_footer") {
            R4MusicFooter(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
    }

    if (showEditUsername) {
        AlertDialog(
            onDismissRequest = { showEditUsername = false },
            containerColor = GlassSurfaceSolid,
            title = { Text("Update Username", color = TextWhite, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editedUsername,
                    onValueChange = { editedUsername = it.take(40) },
                    label = { Text("Your Username") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonGreen,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextWhite,
                        unfocusedTextColor = TextWhite,
                        focusedLabelColor = NeonGreen,
                        unfocusedLabelColor = ArtistLightBlue,
                        cursorColor = NeonGreen
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedUsername.isNotBlank()) {
                            onUpdateUsername(editedUsername)
                            showEditUsername = false
                        }
                    },
                    enabled = editedUsername.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonGreen,
                        contentColor = TextOnNeon
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditUsername = false }) { Text("Cancel", color = PrimaryBlue) }
            }
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(12.dp),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = NeonGreen)
            Text(label, style = MaterialTheme.typography.labelSmall, color = ArtistLightBlue)
        }
    }
}
