package com.example

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.LocalSecretStore
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.SpiderRepository
import com.example.data.ToastKind
import com.example.ui.components.AccentGradientButton
import com.example.ui.components.ChipTone
import com.example.ui.components.GlassCard
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgNote
import com.example.ui.components.SpiderToastBanner
import com.example.ui.screens.AuthOnboardingScreen
import com.example.ui.screens.ChatSheet
import com.example.ui.screens.HomeHudScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.SettingsPage
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.SpiderAiTheme
import com.example.viewmodel.ProfileState
import com.example.viewmodel.SpiderViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before any Firebase AI Logic / Firestore calls or ViewModel creation.
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            SpiderAppRoot(application = application)
        }
    }
}

@Composable
private fun SpiderAppRoot(application: Application) {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var showIntro by rememberSaveable { mutableStateOf(true) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    if (showIntro) {
        SpiderAiTheme(themeMode = "DARK", accentId = "emerald", fontScale = 1.0f) {
            IntroScreen(
                reducedMotion = false,
                onFinish = { showIntro = false }
            )
        }
        return
    }

    val user = currentUser
    if (user == null) {
        SpiderAiTheme(themeMode = "DARK", accentId = "emerald", fontScale = 1.0f) {
            AuthOnboardingScreen(
                isSignedIn = false,
                onSignedIn = { currentUser = auth.currentUser },
                onFinishOnboarding = { _, _ -> }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedSpiderApp(
                user = user,
                application = application
            )
        }
    }
}

@Composable
private fun AuthenticatedSpiderApp(
    user: FirebaseUser,
    application: Application
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val repository = remember(user.uid) {
        val dbId = context.getString(R.string.firestore_database_id)
        SpiderRepository(FirebaseFirestore.getInstance(dbId))
    }
    val secretStore = remember(user.uid) { LocalSecretStore(context) }

    val vm: SpiderViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                SpiderViewModel(
                    uid = user.uid,
                    appContext = application,
                    repository = repository,
                    secretStore = secretStore
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val messages by vm.messages.collectAsStateWithLifecycle()
    val thirdPartyKeys by vm.thirdPartyKeys.collectAsStateWithLifecycle()
    val orbState by vm.orbState.collectAsStateWithLifecycle()
    val audioLevel by vm.audioLevel.collectAsStateWithLifecycle()
    val statusLine by vm.statusLine.collectAsStateWithLifecycle()
    val streamingReply by vm.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by vm.isGenerating.collectAsStateWithLifecycle()
    val isSessionActive by vm.isSessionActive.collectAsStateWithLifecycle()
    val speakingMessageId by vm.speakingMessageId.collectAsStateWithLifecycle()
    val previewingVoiceId by vm.previewingVoiceId.collectAsStateWithLifecycle()
    val isTestingKey by vm.isTestingKey.collectAsStateWithLifecycle()
    val volume by vm.volume.collectAsStateWithLifecycle()
    val isMuted by vm.isMuted.collectAsStateWithLifecycle()
    val toast by vm.toast.collectAsStateWithLifecycle()
    val lastErrorPrompt by vm.lastErrorPrompt.collectAsStateWithLifecycle()

    var showChat by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var settingsInitialPage by remember { mutableStateOf(SettingsPage.HOME) }
    var reopenOnboarding by rememberSaveable { mutableStateOf(false) }

    val (providerChipText, providerReady) = remember(settings.voiceProvider, thirdPartyKeys) {
        vm.activeProviderChip(settings, thirdPartyKeys)
    }

    val performSignOut: () -> Unit = {
        vm.stopAllVoiceActivity()
        showChat = false
        showSettings = false
        reopenOnboarding = false
        signOutUser(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    SpiderAiTheme(
        themeMode = settings.themeMode,
        accentId = settings.accentId,
        fontScale = settings.fontScale.toFloat().coerceIn(0.85f, 1.25f)
    ) {
        val tokens = LocalSpiderTokens.current

        Box(modifier = Modifier.fillMaxSize()) {
            when (val pState = profileState) {
                ProfileState.Loading -> {
                    MagicGlassBackdrop()
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = tokens.accent,
                            strokeWidth = 3.dp
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "Syncing Spider profile…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.inkSecondary
                        )
                    }
                }

                is ProfileState.Error -> {
                    MagicGlassBackdrop()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        GlassCard(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
                            Text(
                                text = "Sync Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = tokens.inkPrimary
                            )
                            Spacer(Modifier.height(10.dp))
                            MgNote(text = pState.message, tone = ChipTone.ROSE)
                            Spacer(Modifier.height(16.dp))
                            AccentGradientButton(
                                text = "Sign Out",
                                onClick = performSignOut,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                is ProfileState.Ready -> {
                    val profile = pState.profile
                    val needsOnboarding = profile == null || !profile.onboardingComplete || reopenOnboarding

                    if (needsOnboarding) {
                        AuthOnboardingScreen(
                            isSignedIn = true,
                            initialUserName = profile?.displayName?.ifBlank { user.displayName.orEmpty() }
                                ?: user.displayName.orEmpty(),
                            initialAssistantName = profile?.assistantName?.ifBlank { "Spider AI" }
                                ?: "Spider AI",
                            onSignedIn = {},
                            onFinishOnboarding = { displayName, assistantName ->
                                vm.saveOnboarding(displayName, assistantName) {
                                    reopenOnboarding = false
                                }
                            }
                        )
                    } else {
                        val assistantName = profile.assistantName.ifBlank { "Spider AI" }

                        HomeHudScreen(
                            assistantName = assistantName,
                            orbState = orbState,
                            audioLevel = audioLevel,
                            statusLine = statusLine,
                            providerChipText = providerChipText,
                            providerReady = providerReady,
                            isSessionActive = isSessionActive,
                            hasPendingNoticeDot = !providerReady,
                            volume = volume,
                            isMuted = isMuted,
                            settings = settings,
                            onToggleVoice = { vm.toggleVoiceSession() },
                            onQuickSend = { text ->
                                showChat = true
                                vm.sendMessage(text)
                            },
                            onVolumeChange = { vm.setVolumeLevel(it) },
                            onToggleMute = { vm.toggleMute() },
                            onOpenChat = { showChat = true },
                            onOpenSettings = {
                                settingsInitialPage = SettingsPage.HOME
                                showSettings = true
                            },
                            onOpenVoiceSettings = {
                                settingsInitialPage = SettingsPage.VOICE
                                showSettings = true
                            },
                            onPermissionDenied = {
                                vm.showToast(
                                    message = "Microphone permission is needed for voice input.",
                                    kind = ToastKind.AMBER,
                                    code = "PERM"
                                )
                            }
                        )

                        AnimatedVisibility(
                            visible = showChat,
                            enter = fadeIn() + slideInVertically { it / 3 },
                            exit = fadeOut() + slideOutVertically { it / 3 }
                        ) {
                            ChatSheet(
                                assistantName = assistantName,
                                messages = messages,
                                streamingReply = streamingReply,
                                isGenerating = isGenerating,
                                speakingMessageId = speakingMessageId,
                                lastErrorPrompt = lastErrorPrompt,
                                onSend = { text -> vm.sendMessage(text) },
                                onStopGenerating = { vm.stopGeneration() },
                                onListenToggle = { msg -> vm.speakText(msg.content, msg.id) },
                                onCodeAction = { action, code -> vm.runCodeAction(action, code) },
                                onToggleHidden = { msg -> vm.toggleMessageHidden(msg.id, msg.hiddenFlag) },
                                onDelete = { msg -> vm.deleteMessage(msg.id) },
                                onCopiedToast = { msg -> vm.showToast(msg, ToastKind.OK) },
                                onClose = { showChat = false }
                            )
                        }

                        AnimatedVisibility(
                            visible = showSettings,
                            enter = fadeIn() + slideInVertically { it / 5 },
                            exit = fadeOut() + slideOutVertically { it / 5 }
                        ) {
                            SettingsScreen(
                                initialPage = settingsInitialPage,
                                userEmail = user.email.orEmpty(),
                                profile = profile,
                                settings = settings,
                                thirdPartyKeys = thirdPartyKeys,
                                providerChipText = providerChipText,
                                providerReady = providerReady,
                                previewingVoiceId = previewingVoiceId,
                                isTestingKey = isTestingKey,
                                voicesForProvider = vm::voicesFor,
                                onUpdateSettings = { transform -> vm.updateSettings(transform) },
                                onPreviewVoice = { spec -> vm.previewVoice(spec) },
                                onTestElevenLabsKey = { key -> vm.testAndSaveElevenLabsKey(key) },
                                onClearElevenLabsKey = { vm.clearElevenLabsKey() },
                                onTestGrokKey = { key -> vm.testAndSaveGrokKey(key) },
                                onClearGrokKey = { vm.clearGrokKey() },
                                onReopenOnboarding = {
                                    showSettings = false
                                    reopenOnboarding = true
                                },
                                onSignOut = performSignOut,
                                onClose = { showSettings = false }
                            )
                        }
                    }
                }
            }

            // Floating toast overlay above bottom bar
            SpiderToastBanner(
                toast = toast,
                onDismiss = { vm.dismissToast() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 96.dp)
            )
        }
    }
}
