package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferences
import com.example.data.remote.AdminRepository
import com.example.data.remote.AuthAndProfileRepository
import com.example.data.remote.CallRepository
import com.example.data.remote.MessagingRepository
import com.example.data.remote.SocialRepository
import com.example.data.remote.StudySyncRepository
import com.example.data.remote.UiState
import com.example.data.remote.signOutUser
import com.example.ui.auth.AppPinLockScreen
import com.example.ui.auth.AuthGateScreen
import com.example.ui.auth.CommunityRegistrationScreen
import com.example.ui.components.GlassCard
import com.example.ui.components.OFFICIAL_APP_NAME
import com.example.ui.components.OFFICIAL_TAGLINE
import com.example.ui.components.SmartAtmosphericBackground
import com.example.ui.components.SmartSecondaryButton
import com.example.ui.navigation.SmartStudyMainShell
import com.example.ui.theme.LocalSmartStudyColors
import com.example.ui.theme.SmartStudyTheme
import com.example.ui.viewmodel.AuthAndSessionViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.SecretChatViewModel
import com.example.ui.viewmodel.StudyViewModel
import com.example.ui.viewmodel.VoiceCallViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

import com.example.ui.messaging.ScreenCaptureEventBus

class MainActivity : FragmentActivity() {
    private var screenCaptureCallback: Any? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = android.app.Activity.ScreenCaptureCallback {
                ScreenCaptureEventBus.notifyCaptured()
            }
            screenCaptureCallback = cb
            try {
                registerScreenCaptureCallback(ContextCompat.getMainExecutor(this), cb)
            } catch (_: SecurityException) {
                // Safe fallback if OS denies capture detection callback
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = screenCaptureCallback as? android.app.Activity.ScreenCaptureCallback
            if (cb != null) {
                try {
                    unregisterScreenCaptureCallback(cb)
                } catch (_: Exception) {}
            }
            screenCaptureCallback = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appPrefs = AppPreferences(applicationContext)
        val roomDb = AppDatabase.getInstance(applicationContext)
        val authRepo = AuthAndProfileRepository(applicationContext)
        val studyRepo = StudySyncRepository(roomDb.studyDao(), applicationContext)
        val msgRepo = MessagingRepository(applicationContext)
        val socialRepo = SocialRepository(applicationContext)
        val callRepo = CallRepository(applicationContext)
        val adminRepo = AdminRepository(applicationContext)

        setContent {
            val localPrefs by appPrefs.prefsFlow.collectAsStateWithLifecycle(initialValue = com.example.data.local.LocalSecurityPrefs())
            val appConfig by authRepo.observeAppConfig().collectAsStateWithLifecycle(initialValue = com.example.data.model.AppConfig())
            val authUser by remember { Firebase.auth.authStateFlow() }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            var splashFinished by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(700L)
                splashFinished = true
            }

            // Apply Screen Privacy FLAG_SECURE dynamically
            LaunchedEffect(localPrefs.screenPrivacyEnabled) {
                if (localPrefs.screenPrivacyEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            SmartStudyTheme(darkTheme = localPrefs.darkTheme) {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                Crossfade(
                    targetState = splashFinished,
                    animationSpec = tween(durationMillis = 360),
                    label = "splash_crossfade"
                ) { isReady ->
                    if (!isReady) {
                        BrandedSplashLoadingScreen(appConfig = appConfig)
                    } else {
                        val user = authUser
                        if (user == null) {
                            AuthGateScreen(
                                appConfig = appConfig,
                                onAuthSuccess = {}
                            )
                        } else {
                            val uid = user.uid
                            key(uid) {
                                val authVm: AuthAndSessionViewModel = viewModel(
                                    key = "auth_$uid",
                                    factory = viewModelFactory {
                                        initializer { AuthAndSessionViewModel(authRepo, appPrefs, uid) }
                                    }
                                )
                                val studyVm: StudyViewModel = viewModel(
                                    key = "study_$uid",
                                    factory = viewModelFactory {
                                        initializer { StudyViewModel(studyRepo, uid) }
                                    }
                                )
                                val communityVm: CommunityViewModel = viewModel(
                                    key = "comm_$uid",
                                    factory = viewModelFactory {
                                        initializer { CommunityViewModel(msgRepo, socialRepo, callRepo, adminRepo, appPrefs, uid) }
                                    }
                                )
                                val voiceVm: VoiceCallViewModel = viewModel(
                                    key = "voice_$uid",
                                    factory = viewModelFactory {
                                        initializer { VoiceCallViewModel(callRepo, uid) }
                                    }
                                )
                                val secretVm: SecretChatViewModel = viewModel(
                                    key = "secret_$uid",
                                    factory = viewModelFactory {
                                        initializer { SecretChatViewModel(appPrefs, authRepo, uid) }
                                    }
                                )

                                val lifecycleOwner = LocalLifecycleOwner.current
                                DisposableEffect(lifecycleOwner, uid) {
                                    val observer = LifecycleEventObserver { _, event ->
                                        when (event) {
                                            Lifecycle.Event.ON_STOP -> secretVm.onAppBackgrounded()
                                            Lifecycle.Event.ON_START -> secretVm.onAppForegrounded()
                                            else -> {}
                                        }
                                    }
                                    lifecycleOwner.lifecycle.addObserver(observer)
                                    onDispose {
                                        lifecycleOwner.lifecycle.removeObserver(observer)
                                    }
                                }

                                val myProfileState by authVm.myProfileState.collectAsStateWithLifecycle()
                                val myPrivateState by authVm.myPrivateState.collectAsStateWithLifecycle()
                                val roleState by authVm.roleState.collectAsStateWithLifecycle()
                                val userRole by authVm.userRole.collectAsStateWithLifecycle()
                                val appUnlocked by authVm.appUnlocked.collectAsStateWithLifecycle()
                                val isSubmitting by authVm.isSubmitting.collectAsStateWithLifecycle()
                                val banner by authVm.statusBanner.collectAsStateWithLifecycle()

                                val handleSignOut: () -> Unit = {
                                    secretVm.lockSecretChat("Signed out")
                                    signOutUser(credentialManager, scope) {}
                                }

                                when (val pState = myProfileState) {
                                    is UiState.Loading -> {
                                        BrandedSplashLoadingScreen(appConfig = appConfig)
                                    }
                                    is UiState.Error -> {
                                        BlockingStatusScreen(
                                            title = "Connection Error",
                                            message = pState.message,
                                            onSignOut = handleSignOut
                                        )
                                    }
                                    is UiState.Success -> {
                                        if (roleState is UiState.Loading) {
                                            BrandedSplashLoadingScreen(appConfig = appConfig)
                                        } else {
                                            val profile = pState.data
                                            val priv = (myPrivateState as? UiState.Success)?.data
                                            if (profile == null) {
                                                CommunityRegistrationScreen(
                                                    appConfig = appConfig,
                                                    isSubmitting = isSubmitting,
                                                    bannerMessage = banner,
                                                    onCheckUsername = authVm::checkUsername,
                                                    onRegister = authVm::registerAccount,
                                                    onSignOut = handleSignOut
                                                )
                                            } else if (profile.accountStatus != "active") {
                                                BlockingStatusScreen(
                                                    title = "Account ${profile.accountStatus.replaceFirstChar { it.uppercase() }}",
                                                    message = "Your account has been ${profile.accountStatus} by an administrator. Contact your community admin for review.",
                                                    onSignOut = handleSignOut
                                                )
                                            } else if (appConfig.maintenanceMode && !userRole.isAdminAccessAllowed) {
                                                BlockingStatusScreen(
                                                    title = "Scheduled Maintenance",
                                                    message = appConfig.maintenanceMessage.ifBlank {
                                                        "${appConfig.appName} is temporarily in maintenance mode. Please check back shortly."
                                                    },
                                                    onSignOut = handleSignOut
                                                )
                                            } else if (localPrefs.appPinHash.isNotBlank() && !appUnlocked) {
                                                AppPinLockScreen(
                                                    biometricEnabled = localPrefs.biometricEnabled,
                                                    bannerMessage = banner,
                                                    onVerifyPin = authVm::verifyPinAndUnlock,
                                                    onBiometricSuccess = authVm::unlockWithBiometric
                                                )
                                            } else {
                                                SmartStudyMainShell(
                                                    appConfig = appConfig,
                                                    myProfile = profile,
                                                    myPrivate = priv,
                                                    localPrefs = localPrefs,
                                                    userRole = userRole,
                                                    currentUserEmail = user.email ?: "",
                                                    authVm = authVm,
                                                    studyVm = studyVm,
                                                    communityVm = communityVm,
                                                    voiceVm = voiceVm,
                                                    secretVm = secretVm,
                                                    onSignOut = handleSignOut
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandedSplashLoadingScreen(appConfig: com.example.data.model.AppConfig) {
    val ext = LocalSmartStudyColors.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "splash_logo_scale"
    )
    val pulseTransition = rememberInfiniteTransition(label = "splash_glow_pulse")
    val glowScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_glow_scale"
    )

    SmartAtmosphericBackground(modifier = Modifier.systemBarsPadding()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(152.dp)
                            .graphicsLayer { scaleX = glowScale; scaleY = glowScale }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(
                                        ext.peachAccent.copy(alpha = 0.42f),
                                        ext.softPink.copy(alpha = 0.35f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_smart_study_art),
                        contentDescription = "$OFFICIAL_APP_NAME Logo",
                        modifier = Modifier
                            .size(98.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(RoundedCornerShape(28.dp))
                            .border(
                                2.dp,
                                Brush.linearGradient(listOf(Color.White, ext.peachAccent)),
                                RoundedCornerShape(28.dp)
                            ),
                        contentScale = ContentScale.Crop
                    )
                }

                Text(
                    text = appConfig.appName.ifBlank { OFFICIAL_APP_NAME },
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = OFFICIAL_TAGLINE,
                    style = MaterialTheme.typography.titleMedium,
                    color = ext.coralAccent,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.6.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BlockingStatusScreen(
    title: String,
    message: String,
    onSignOut: () -> Unit
) {
    SmartAtmosphericBackground(modifier = Modifier.systemBarsPadding()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth(),
                accentBorder = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.Shield,
                            contentDescription = title,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Text(
                        message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    SmartSecondaryButton(
                        text = "Sign Out",
                        onClick = onSignOut,
                        icon = Icons.AutoMirrored.Filled.Logout,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

private fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}
