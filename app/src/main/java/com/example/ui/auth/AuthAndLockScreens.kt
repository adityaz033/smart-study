package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.remote.AuthAndProfileRepository
import com.example.data.remote.MediaCompressionHelper
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.findActivity
import com.example.data.remote.onGoogleSignInClicked
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartErrorBanner
import com.example.ui.components.SmartPrimaryButton
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.components.SmartTextField
import com.example.ui.components.SmartTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartRadius
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

enum class AuthStage {
    WELCOME,
    LOGIN,
    RECOVERY
}

@Composable
fun AuthGateScreen(
    appConfig: AppConfig,
    initialStage: AuthStage = AuthStage.WELCOME,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var stage by remember { mutableStateOf(initialStage) }
    var isCreatingAccountFlow by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var usernameHint by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    BackHandler(enabled = stage != AuthStage.WELCOME) {
        stage = when (stage) {
            AuthStage.RECOVERY -> AuthStage.LOGIN
            AuthStage.LOGIN -> AuthStage.WELCOME
            AuthStage.WELCOME -> AuthStage.WELCOME
        }
    }

    SmartAtmosphericBackground(
        modifier = Modifier
            .systemBarsPadding()
            .imePadding()
    ) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "auth_stage_transition"
        ) { currentStage ->
            when (currentStage) {
                AuthStage.WELCOME -> WelcomeStageContent(
                    appConfig = appConfig,
                    onSignInClick = {
                        isCreatingAccountFlow = false
                        errorMsg = null
                        stage = AuthStage.LOGIN
                    },
                    onCreateAccountClick = {
                        isCreatingAccountFlow = true
                        errorMsg = null
                        stage = AuthStage.LOGIN
                    }
                )

                AuthStage.LOGIN -> LoginStageContent(
                    appConfig = appConfig,
                    isCreatingAccountFlow = isCreatingAccountFlow,
                    usernameHint = usernameHint,
                    onUsernameHintChange = { usernameHint = AuthAndProfileRepository.normalizeUsername(it) },
                    isLoading = isLoading,
                    errorMsg = errorMsg,
                    onBack = { stage = AuthStage.WELCOME },
                    onForgotClick = { stage = AuthStage.RECOVERY },
                    onSwitchMode = { isCreatingAccountFlow = !isCreatingAccountFlow },
                    onGoogleContinue = {
                        isLoading = true
                        errorMsg = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    }
                )

                AuthStage.RECOVERY -> RecoveryStageContent(
                    appConfig = appConfig,
                    onBackToLogin = { stage = AuthStage.LOGIN }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeStageContent(
    appConfig: AppConfig,
    onSignInClick: () -> Unit,
    onCreateAccountClick: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.94f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "welcome_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BrandLogoBadge(appConfig = appConfig, size = 56.dp)
                Column {
                    Text(
                        text = appConfig.appName.ifBlank { OFFICIAL_APP_NAME },
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = OFFICIAL_TAGLINE,
                        style = MaterialTheme.typography.labelLarge,
                        color = ext.coralAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Fresh Bright Onboarding Hero Card
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = ext.peachAccent.copy(alpha = 0.85f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_onboarding_welcome_bright),
                    contentDescription = "Smart Study workspace",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(topStart = SmartRadius.lg, topEnd = SmartRadius.lg)),
                    contentScale = ContentScale.Crop
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Study smarter, stay connected.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your notes, math suite, timetable, flashcards, stories, and friends — all in one bright, joyful space.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatusPill("Offline Study Suite", ext.mintProgress, Icons.AutoMirrored.Filled.MenuBook)
                StatusPill("Stories & Collections", ext.coralAccent, Icons.Filled.Groups)
                StatusPill("Cloud Synced", ext.goldAccent, Icons.Filled.Shield)
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(top = 24.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmartPrimaryButton(
                text = "Create Account",
                onClick = onCreateAccountClick,
                icon = Icons.Filled.PersonAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_create_account_button")
            )
            SmartSecondaryButton(
                text = "I Already Have an Account — Sign In",
                onClick = onSignInClick,
                icon = Icons.AutoMirrored.Filled.Login,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_sign_in_button")
            )
        }
    }
}

@Composable
private fun LoginStageContent(
    appConfig: AppConfig,
    isCreatingAccountFlow: Boolean,
    usernameHint: String,
    onUsernameHintChange: (String) -> Unit,
    isLoading: Boolean,
    errorMsg: String?,
    onBack: () -> Unit,
    onForgotClick: () -> Unit,
    onSwitchMode: () -> Unit,
    onGoogleContinue: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SmartTopBar(
            title = if (isCreatingAccountFlow) "Get Started" else "Welcome Back",
            subtitle = appConfig.appName.ifBlank { OFFICIAL_APP_NAME },
            onBack = onBack,
            backTestTag = "login_back_button"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(6.dp))
            BrandLogoBadge(appConfig = appConfig, size = 72.dp)

            Text(
                text = if (isCreatingAccountFlow) {
                    "Create your Smart Study account"
                } else {
                    "Sign in to ${appConfig.appName.ifBlank { OFFICIAL_APP_NAME }}"
                },
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isCreatingAccountFlow) {
                    "Verify your Google identity in one tap, then choose your @username, display name, and optional App Lock PIN."
                } else {
                    "One-tap verified sign-in links you straight back to your notes, timetable, and friends."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 460.dp)
            )

            GlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            ) {
                if (!isCreatingAccountFlow) {
                    SmartTextField(
                        value = usernameHint,
                        onValueChange = onUsernameHintChange,
                        label = "Your @username (optional quick check)",
                        placeholder = "e.g. aarav_07",
                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_hint_input")
                    )
                    Spacer(Modifier.height(14.dp))
                }

                SmartErrorBanner(errorMsg)
                if (errorMsg != null) Spacer(Modifier.height(12.dp))

                SmartPrimaryButton(
                    text = if (isCreatingAccountFlow) "Continue with Google to Register" else "Sign In with Google",
                    onClick = onGoogleContinue,
                    loading = isLoading,
                    icon = Icons.Filled.VerifiedUser,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_sign_in_button")
                )

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onForgotClick,
                        modifier = Modifier.testTag("forgot_password_info_button")
                    ) {
                        Text("Forgot PIN / Recovery?")
                    }
                    TextButton(
                        onClick = onSwitchMode,
                        modifier = Modifier.testTag("switch_auth_mode_button")
                    ) {
                        Text(if (isCreatingAccountFlow) "Sign In instead" else "Create Account")
                    }
                }
            }
        }
    }
}

@Composable
private fun RecoveryStageContent(
    appConfig: AppConfig,
    onBackToLogin: () -> Unit
) {
    val ext = LocalSmartStudyColors.current
    Column(modifier = Modifier.fillMaxSize()) {
        SmartTopBar(
            title = "Account Recovery",
            subtitle = appConfig.appName.ifBlank { OFFICIAL_APP_NAME },
            onBack = onBackToLogin,
            backTestTag = "recovery_back_button"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                        Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ext.softPink),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.LockReset, contentDescription = null, tint = ext.coralAccent)
                    }
                    Column {
                        Text("Recovering Access Safely", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Verified email & Admin-assisted PIN reset", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(Modifier.height(14.dp))
                RecoveryStepRow(
                    step = "1",
                    title = "Google Account Sign-In",
                    body = "Your Smart Study identity is protected by Google Credential Manager. If you changed devices, simply sign in with the same verified Google email.",
                    accent = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(10.dp))
                RecoveryStepRow(
                    step = "2",
                    title = "Verified Email Requirement",
                    body = "Email-based account recovery is strictly enabled only for verified email addresses to protect your profile from unauthorized resets.",
                    accent = ext.mintProgress
                )
                Spacer(Modifier.height(10.dp))
                RecoveryStepRow(
                    step = "3",
                    title = "Forgot Your App Lock PIN?",
                    body = "Contact your authorized Smart Study Admin. They can trigger an audited reset from the Admin Panel so you can choose a new PIN on next login.",
                    accent = ext.coralAccent
                )

                Spacer(Modifier.height(18.dp))
                SmartPrimaryButton(
                    text = "Back to Sign In",
                    onClick = onBackToLogin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recovery_return_login_button")
                )
            }
        }
    }
}

@Composable
private fun RecoveryStepRow(step: String, title: String, body: String, accent: Color) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Text(step, style = MaterialTheme.typography.labelLarge, color = accent, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun CommunityRegistrationScreen(
    appConfig: AppConfig,
    isSubmitting: Boolean,
    bannerMessage: String?,
    onCheckUsername: (String, (Boolean, String) -> Unit) -> Unit,
    onRegister: (
        username: String,
        displayName: String,
        mobileNumber: String,
        email: String,
        avatarBase64: String,
        consentAccepted: Boolean,
        optionalAppPin: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalSmartStudyColors.current
    val firebaseUser = remember {
        try { Firebase.auth.currentUser } catch (_: IllegalStateException) { null }
    }
    var username by remember { mutableStateOf("") }
    var usernameCheckMsg by remember { mutableStateOf<String?>(null) }
    var usernameValid by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf(firebaseUser?.displayName ?: "") }
    var email by remember { mutableStateOf(firebaseUser?.email ?: "") }
    var mobileNumber by remember { mutableStateOf("") }
    var optionalPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var avatarBase64 by remember { mutableStateOf("") }
    // CRITICAL: Must NEVER be preselected!
    var privacyConsentAccepted by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            MediaCompressionHelper.compressImageToBase64(context, uri, maxDim = 320, maxBytes = 120_000)
                .onSuccess { avatarBase64 = it.base64Data }
                .onFailure { localError = it.message }
        }
    }

    SmartAtmosphericBackground(
        modifier = Modifier
            .systemBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BrandLogoBadge(appConfig = appConfig, size = 46.dp)
                Column(Modifier.weight(1f)) {
                    Text("Create Your Profile", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Join ${appConfig.appName.ifBlank { OFFICIAL_APP_NAME }} in under a minute",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onSignOut) { Text("Switch") }
            }

            // Optional Photo Card
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    UserAvatar(displayName = displayName.ifBlank { "S" }, avatarBase64 = avatarBase64, size = 60.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Profile Photo (Optional)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Shown on your profile, stories & feed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    SmartSecondaryButton(
                        text = if (avatarBase64.isBlank()) "Upload" else "Change",
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        icon = Icons.Outlined.PhotoCamera,
                        modifier = Modifier.testTag("pick_avatar_button")
                    )
                }
            }

            // Core Identity Fields
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
            ) {
                Text("Personal Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartTextField(
                        value = username,
                        onValueChange = {
                            username = AuthAndProfileRepository.normalizeUsername(it)
                            usernameCheckMsg = null
                            usernameValid = false
                        },
                        label = "Unique Username *",
                        placeholder = "e.g. aarav_07",
                        leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reg_username_input")
                    )
                    SmartSecondaryButton(
                        text = "Check",
                        onClick = {
                            onCheckUsername(username) { ok, msg ->
                                usernameValid = ok
                                usernameCheckMsg = msg
                            }
                        },
                        modifier = Modifier.testTag("check_username_button")
                    )
                }
                if (usernameCheckMsg != null) {
                    Spacer(Modifier.height(6.dp))
                    StatusPill(
                        text = usernameCheckMsg ?: "",
                        color = if (usernameValid) ext.mintProgress else MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(12.dp))
                SmartTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = "Display Name *",
                    placeholder = "How friends see you",
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_display_name_input")
                )

                Spacer(Modifier.height(12.dp))
                SmartTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = "Email Address *",
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    supportingText = {
                        val v = firebaseUser?.isEmailVerified == true
                        Text(if (v) "Verified email — recovery supported" else "Unverified email — verify with Google for recovery")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_email_input")
                )

                Spacer(Modifier.height(12.dp))
                SmartTextField(
                    value = mobileNumber,
                    onValueChange = { mobileNumber = it },
                    label = "Mobile Number (Optional)",
                    placeholder = "+91 98765 43210",
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    supportingText = {
                        Text("You can skip verification now and verify anytime later in Settings.")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_mobile_input")
                )

                Spacer(Modifier.height(12.dp))
                SmartTextField(
                    value = optionalPin,
                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) optionalPin = it },
                    label = "Optional App Lock PIN (4–8 digits)",
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_pin_input")
                )
                if (optionalPin.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    SmartTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) confirmPin = it },
                        label = "Confirm App Lock PIN",
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Mandatory Disclosed Privacy & Admin Chat Access Disclosure
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
            ) {
                var showFullPolicyDialog by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Privacy & Community Safety", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { showFullPolicyDialog = true },
                        modifier = Modifier.testTag("reg_view_full_policy_button")
                    ) {
                        Text("Full Policy")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    PRIVACY_DISCLOSURE_TEXT,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (showFullPolicyDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showFullPolicyDialog = false },
                        containerColor = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(24.dp),
                        title = { Text("Social Experience Terms & Safety Policy", fontWeight = FontWeight.Bold) },
                        text = {
                            androidx.compose.foundation.lazy.LazyColumn(modifier = Modifier.height(320.dp)) {
                                item {
                                    Text(
                                        com.example.ui.social.SOCIAL_EXPERIENCE_FULL_POLICY_TEXT,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showFullPolicyDialog = false }) { Text("Close") }
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = privacyConsentAccepted,
                        onCheckedChange = { privacyConsentAccepted = it },
                        modifier = Modifier.testTag("privacy_consent_checkbox")
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "I agree to the Smart Study Privacy Policy and Disclosed Admin Moderation notice.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SmartErrorBanner(
                message = localError ?: bannerMessage,
                modifier = Modifier.widthIn(max = 560.dp)
            )

            SmartPrimaryButton(
                text = "Activate My Account",
                onClick = {
                    localError = null
                    if (optionalPin.isNotEmpty() && (optionalPin.length < 4 || optionalPin != confirmPin)) {
                        localError = "App PIN must be 4–8 digits and match confirmation"
                        return@SmartPrimaryButton
                    }
                    if (!privacyConsentAccepted) {
                        localError = "Please review and accept the Privacy & Community Safety disclosure first."
                        return@SmartPrimaryButton
                    }
                    onRegister(
                        username,
                        displayName,
                        mobileNumber,
                        email,
                        avatarBase64,
                        privacyConsentAccepted,
                        optionalPin
                    )
                },
                enabled = privacyConsentAccepted,
                loading = isSubmitting,
                icon = Icons.Outlined.CheckCircle,
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .testTag("activate_account_button")
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun AppPinLockScreen(
    biometricEnabled: Boolean,
    bannerMessage: String?,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }

    fun triggerBiometric() {
        val activity = context.findActivity() as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onBiometricSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Smart Study")
            .setSubtitle("Verify your identity to continue")
            .setNegativeButtonText("Use PIN")
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) triggerBiometric()
    }

    SmartAtmosphericBackground(
        modifier = Modifier
            .systemBarsPadding()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Lock,
                            contentDescription = "Locked",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text("Smart Study Locked", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Enter your App Lock PIN to unlock your workspace",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    SmartTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) pinInput = it },
                        label = "App Lock PIN",
                        trailingIcon = {
                            IconButton(onClick = { showPin = !showPin }) {
                                Icon(
                                    if (showPin) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                                )
                            }
                        },
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_input")
                    )
                    SmartErrorBanner(bannerMessage)
                    SmartPrimaryButton(
                        text = "Unlock Workspace",
                        onClick = {
                            if (!onVerifyPin(pinInput)) pinInput = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_pin_button")
                    )
                    if (biometricEnabled) {
                        SmartSecondaryButton(
                            text = "Unlock with Biometrics",
                            onClick = { triggerBiometric() },
                            icon = Icons.Filled.Fingerprint,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

const val PRIVACY_DISCLOSURE_TEXT =
    "1. Transport & Non-E2EE Notice: Communications use HTTPS/TLS in transit. " +
        "Smart Study does NOT claim end-to-end encryption (E2EE) on stored chats, Memories, or social media.\n\n" +
        "2. Disclosed Admin Chat & Memories Review: For content safety, abuse moderation, and reported-content investigation, " +
        "authorized Admins can inspect stored conversations and Memories through the Disclosed Admin Panel.\n\n" +
        "3. Mandatory Audit Trail: Admin inspections require fresh authentication, server-verified Admin authorization, " +
        "and record an immutable entry in admin_logs.\n\n" +
        "4. Disappearing Content & Screenshots: Disappearing timers and OS-dependent screenshot notifications (Android 14+ when enabled) " +
        "cannot prevent external cameras or recipients from saving content."
