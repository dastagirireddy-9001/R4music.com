package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.local.UserAuthOutcome
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassPillButton
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.R4MusicLogo
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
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

/**
 * Blue + Neon Green Glass User Login / Signup Screen:
 * - Centered R4music White + Neon Green dot logo
 * - Center Glass Card with Name & Password inputs
 * - LOGIN button: Blue (#1E90FF) to Neon Green (#00FF88) gradient
 * - SIGNUP button: Frosted Glass pill
 * - Hidden 5-tap on logo/footer opens /admin for Admin Sunny.
 */
@Composable
fun UserLoginScreen(
    onLogin: (String, String) -> UserAuthOutcome,
    onSignUp: (String, String) -> UserAuthOutcome,
    onOpenAdminHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    fun handleLogoSecretTap() {
        val now = System.currentTimeMillis()
        secretTapCount = if (now - lastTapMs <= 1600L) secretTapCount + 1 else 1
        lastTapMs = now
        if (secretTapCount >= 5) {
            secretTapCount = 0
            onOpenAdminHidden()
        }
    }

    fun submitLogin() {
        errorMessage = null
        successMessage = null
        when (val outcome = onLogin(name, password)) {
            is UserAuthOutcome.Success -> successMessage = outcome.message
            is UserAuthOutcome.Error -> errorMessage = outcome.message
        }
    }

    fun submitSignUp() {
        errorMessage = null
        successMessage = null
        when (val outcome = onSignUp(name, password)) {
            is UserAuthOutcome.Success -> successMessage = outcome.message
            is UserAuthOutcome.Error -> errorMessage = outcome.message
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

    GlassBackdrop(modifier = modifier.testTag("user_login_screen")) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            ) {
                R4MusicLogo(
                    compact = false,
                    showTagline = true,
                    badgeSize = 58.dp,
                    titleFontSize = 32.sp,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { handleLogoSecretTap() }
                        )
                        .testTag("user_login_logo")
                )

                Text(
                    text = "Sign in or create your account to listen to music",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ArtistLightBlue,
                    textAlign = TextAlign.Center
                )

                // Center Glass Card
                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = {
                                name = it.take(36)
                                errorMessage = null
                            },
                            label = { Text("Enter Your Name") },
                            placeholder = { Text("e.g. Ramu", color = TextMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = PrimaryBlue)
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_login_name_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it.take(64)
                                errorMessage = null
                            },
                            label = { Text("Enter Password") },
                            placeholder = { Text("Your password", color = TextMuted) },
                            leadingIcon = {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = PrimaryBlue)
                            },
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
                            keyboardActions = KeyboardActions(onDone = { submitLogin() }),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_login_password_input")
                        )

                        if (errorMessage != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(RedGlassFill)
                                    .border(1.dp, RedGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("user_login_error_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextWhite
                                )
                            }
                        }

                        if (successMessage != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(GreenGlassFill)
                                    .border(1.dp, GreenGlassBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("user_login_success_banner")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = NeonGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = successMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = NeonGreen
                                )
                            }
                        }

                        // Blue (#1E90FF) to Neon Green (#00FF88) Gradient LOGIN Button
                        GradientPillButton(
                            onClick = { submitLogin() },
                            height = 52.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_login_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Login,
                                contentDescription = null,
                                tint = TextOnNeon,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LOGIN",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextOnNeon
                            )
                        }

                        // Frosted Glass SIGNUP Button
                        GlassPillButton(
                            onClick = { submitSignUp() },
                            height = 50.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("user_signup_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = NeonGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "CREATE ACCOUNT / SIGNUP",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextWhite
                            )
                        }
                    }
                }

                R4MusicFooter(
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleLogoSecretTap() }
                    )
                )
            }
        }
    }
}

/**
 * Blue + Neon Green Glass Full-Screen Lock Screen displayed when App Lock or User Lock is ON.
 */
@Composable
fun LockedOutScreen(
    isAppLocked: Boolean,
    userName: String,
    onLogout: () -> Unit,
    onOpenAdminHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    fun handleLogoSecretTap() {
        val now = System.currentTimeMillis()
        secretTapCount = if (now - lastTapMs <= 1600L) secretTapCount + 1 else 1
        lastTapMs = now
        if (secretTapCount >= 5) {
            secretTapCount = 0
            onOpenAdminHidden()
        }
    }

    val headline = if (isAppLocked) {
        "R4music Is Locked By Admin, Try Later"
    } else {
        "Your Account Is Locked By Admin"
    }
    val subtitle = if (isAppLocked) {
        "Music playback and browsing are temporarily paused across R4music. Please check back later."
    } else {
        "Your Account Is Locked By R4music Admin${if (userName.isNotBlank()) " ($userName)" else ""}. Songs and playlists are unavailable until unlocked."
    }

    GlassBackdrop(modifier = modifier.testTag("locked_out_screen")) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
            ) {
                R4MusicLogo(
                    compact = false,
                    showTagline = true,
                    badgeSize = 54.dp,
                    titleFontSize = 30.sp,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleLogoSecretTap() }
                    )
                )

                GlassCard(
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(RedGlassFill)
                                .border(1.5.dp, RedGlassBorder, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked",
                                tint = ErrorRed,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Text(
                            text = headline,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("locked_screen_headline")
                        )

                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ArtistLightBlue,
                            textAlign = TextAlign.Center
                        )

                        if (!isAppLocked) {
                            Spacer(modifier = Modifier.height(4.dp))
                            GradientPillButton(
                                onClick = onLogout,
                                height = 50.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("locked_screen_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = TextOnNeon,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Back to Login",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextOnNeon
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
