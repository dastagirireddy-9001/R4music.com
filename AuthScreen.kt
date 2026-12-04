package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.local.LocalAuthManager
import com.example.ui.components.BlueGlassCircleButton
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.GlassCard
import com.example.ui.components.GradientPillButton
import com.example.ui.components.R4MusicFooter
import com.example.ui.components.R4MusicLogo
import com.example.ui.theme.ArtistLightBlue
import com.example.ui.theme.BlueGlassFill
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillSubtle
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.RedGlassBorder
import com.example.ui.theme.RedGlassFill
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextOnNeon
import com.example.ui.theme.TextWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    authManager: LocalAuthManager,
    onBack: (() -> Unit)? = null,
    onAuthSuccess: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val scope = rememberCoroutineScope()
    val savedAccounts by authManager.observeAllAccounts().collectAsStateWithLifecycle(initialValue = emptyList())

    var isSignUpMode by remember(savedAccounts.isEmpty()) { mutableStateOf(savedAccounts.isEmpty()) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val cleanUser = username.trim()
        if (cleanUser.length < 3) {
            errorMessage = "Please enter a username (at least 3 characters)."
            return
        }
        if (password.length < 6) {
            errorMessage = "Password must be at least 6 characters."
            return
        }
        if (isSignUpMode && password != confirmPassword) {
            errorMessage = "Passwords do not match."
            return
        }

        isLoading = true
        errorMessage = null
        scope.launch {
            val result = if (isSignUpMode) {
                authManager.signUp(
                    username = cleanUser,
                    password = password,
                    isAdminAccount = false
                )
            } else {
                authManager.login(
                    username = cleanUser,
                    password = password
                )
            }
            isLoading = false
            result.onSuccess {
                onAuthSuccess?.invoke()
            }.onFailure { err ->
                errorMessage = err.message ?: "Authentication failed."
            }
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

    GlassBackdrop {
        if (onBack != null) {
            BlueGlassCircleButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back to Profile",
                onClick = onBack,
                buttonSize = 48.dp,
                iconSize = 22.dp,
                tint = TextWhite,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .testTag("auth_back_button")
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            R4MusicLogo(
                compact = false,
                showTagline = true,
                badgeSize = 56.dp,
                titleFontSize = 30.sp,
                modifier = Modifier.testTag("auth_r4music_logo")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Welcome to R4music — Sign up or log in with your username & password",
                style = MaterialTheme.typography.bodyMedium,
                color = ArtistLightBlue,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            val chipColors = FilterChipDefaults.filterChipColors(
                containerColor = GlassFill,
                labelColor = ArtistLightBlue,
                selectedContainerColor = BlueGlassFill,
                selectedLabelColor = NeonGreen
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = !isSignUpMode,
                    onClick = {
                        isSignUpMode = false
                        errorMessage = null
                    },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = !isSignUpMode,
                        borderColor = GlassBorder,
                        selectedBorderColor = NeonGreen
                    ),
                    label = { Text("Log In") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_login")
                )
                FilterChip(
                    selected = isSignUpMode,
                    onClick = {
                        isSignUpMode = true
                        errorMessage = null
                    },
                    colors = chipColors,
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSignUpMode,
                        borderColor = GlassBorder,
                        selectedBorderColor = NeonGreen
                    ),
                    label = { Text("Sign Up") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_mode_signup")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            GlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isSignUpMode) "Create Your R4music Account" else "Welcome Back to R4music",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextWhite
                    )

                    if (!isSignUpMode && savedAccounts.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Saved usernames on this device:",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArtistLightBlue
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                savedAccounts.take(5).forEach { acc ->
                                    AssistChip(
                                        onClick = {
                                            username = acc.username
                                            errorMessage = null
                                        },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = GlassFill,
                                            labelColor = TextWhite
                                        ),
                                        label = { Text("@${acc.username}") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Filled.Person,
                                                contentDescription = null,
                                                tint = PrimaryBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it.take(30)
                            errorMessage = null
                        },
                        label = { Text("Username") },
                        placeholder = { Text("e.g. melody_lover_07", color = TextMuted) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = PrimaryBlue) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it.take(64)
                            errorMessage = null
                        },
                        label = { Text("Password") },
                        placeholder = { Text("At least 6 characters", color = TextMuted) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = PrimaryBlue) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                    tint = ArtistLightBlue
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            imeAction = if (isSignUpMode) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (!isSignUpMode && !isLoading) submit() }
                        ),
                        shape = RoundedCornerShape(16.dp),
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                    )

                    if (isSignUpMode) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it.take(64)
                                errorMessage = null
                            },
                            label = { Text("Confirm Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = PrimaryBlue) },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { if (!isLoading) submit() }
                            ),
                            shape = RoundedCornerShape(16.dp),
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("confirm_password_input")
                        )
                    }

                    GradientPillButton(
                        onClick = { submit() },
                        enabled = !isLoading,
                        height = 52.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = TextOnNeon,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isSignUpMode) "Creating account..." else "Logging in...",
                                color = TextOnNeon,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = if (isSignUpMode) "Sign Up" else "Log In",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = TextOnNeon
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            isSignUpMode = !isSignUpMode
                            errorMessage = null
                        },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(
                            text = if (isSignUpMode) {
                                "Already have an account? Log In"
                            } else {
                                "New to R4music? Create a username"
                            },
                            color = NeonGreen
                        )
                    }

                    if (onBack != null) {
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .testTag("continue_as_guest_button")
                        ) {
                            Text(
                                text = "Continue in Guest Mode",
                                color = ArtistLightBlue
                            )
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = RedGlassFill,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, RedGlassBorder, RoundedCornerShape(14.dp))
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = ErrorRed,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            R4MusicFooter()
        }
    }
}
