package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.ui.components.AccentGradientButton
import com.example.ui.components.ChipTone
import com.example.ui.components.GlassCard
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgNote
import com.example.ui.components.SpiderLogoBadge
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderEmerald500
import com.example.ui.theme.SpiderPink400
import com.example.ui.theme.SpiderTeal400

@Composable
fun AuthOnboardingScreen(
    isSignedIn: Boolean,
    initialUserName: String = "",
    initialAssistantName: String = "Spider AI",
    onSignedIn: () -> Unit,
    onFinishOnboarding: (displayName: String, assistantName: String) -> Unit
) {
    val tokens = LocalSpiderTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var step by remember(isSignedIn) { mutableIntStateOf(if (isSignedIn) 1 else 0) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var userName by remember(initialUserName) { mutableStateOf(initialUserName) }
    var assistantName by remember(initialAssistantName) {
        mutableStateOf(initialAssistantName.ifBlank { "Spider AI" })
    }

    LaunchedEffect(Unit) {
        if (!isSignedIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { onSignedIn() },
                onUnauthenticated = {}
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MagicGlassBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))

            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
            ) {
                SpiderLogoBadge(
                    size = 56.dp,
                    cornerRadius = 16.dp,
                    borderColor = SpiderEmerald500.copy(alpha = 0.30f),
                    glowColor = SpiderEmerald500.copy(alpha = 0.35f)
                )
                Column {
                    Text(
                        text = "SPIDER AI",
                        style = MaterialTheme.typography.titleLarge,
                        letterSpacing = 5.sp,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "SETUP • 3 QUICK STEPS",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        letterSpacing = 2.6.sp,
                        color = tokens.tealText.copy(alpha = 0.72f)
                    )
                }
            }

            Spacer(Modifier.height(26.dp))

            // Step chips
            Row(
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                StepChip(index = 0, label = "Google", activeStep = step, accent = SpiderAmber400)
                Box(
                    Modifier
                        .width(18.dp)
                        .height(1.dp)
                        .background(if (step >= 1) SpiderEmerald400.copy(alpha = 0.55f) else tokens.glassBorder)
                )
                StepChip(index = 1, label = "Your Name", activeStep = step, accent = SpiderPink400)
                Box(
                    Modifier
                        .width(18.dp)
                        .height(1.dp)
                        .background(if (step >= 2) SpiderEmerald400.copy(alpha = 0.55f) else tokens.glassBorder)
                )
                StepChip(index = 2, label = "Companion", activeStep = step, accent = SpiderTeal400)
            }

            Spacer(Modifier.height(26.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { if (targetState > initialState) 40 else -40 }) togetherWith
                        (fadeOut() + slideOutHorizontally { if (targetState > initialState) -40 else 40 })
                },
                label = "onboardingStep",
                modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()
            ) { currentStep ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 22.dp
                ) {
                    when (currentStep) {
                        0 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SpiderAmber400.copy(alpha = 0.16f))
                                        .border(1.dp, SpiderAmber400.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = SpiderAmber400,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Connect Spider Cloud",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "NO GEMINI API KEY NEEDED",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.8.sp,
                                        color = tokens.emeraldText
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "Sign in with Google to activate built-in Gemini AI & Text-to-Speech and sync your chat history, custom HUD orb, and voice profile securely across devices.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkSecondary
                            )
                            Spacer(Modifier.height(14.dp))
                            MgNote(
                                text = "ElevenLabs TTS aur Grok Speech-to-Speech optional keys aap baad mein Settings -> Voice & Audio mein add kar sakte hain (sirf device par store hongi).",
                                tone = ChipTone.TEAL
                            )
                            if (authError != null) {
                                Spacer(Modifier.height(12.dp))
                                MgNote(text = authError.orEmpty(), tone = ChipTone.ROSE)
                            }
                            Spacer(Modifier.height(20.dp))
                            if (isSigningIn) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = tokens.accent,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            } else {
                                AccentGradientButton(
                                    text = "Sign in with Google",
                                    leadingIcon = Icons.Rounded.AccountCircle,
                                    onClick = {
                                        authError = null
                                        isSigningIn = true
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = {
                                                isSigningIn = false
                                                onSignedIn()
                                            },
                                            onAuthError = { msg ->
                                                isSigningIn = false
                                                authError = msg
                                            },
                                            onAuthCancelled = {
                                                isSigningIn = false
                                                authError = "Sign-in was cancelled. Tap below to try again."
                                            }
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("google_sign_in_button")
                                )
                            }
                        }

                        1 -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SpiderPink400.copy(alpha = 0.16f))
                                        .border(1.dp, SpiderPink400.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = SpiderPink400,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "What should Spider call you?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "PERSONALIZED GREETING",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.8.sp,
                                        color = tokens.inkTertiary
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            OutlinedTextField(
                                value = userName,
                                onValueChange = { userName = it.take(80) },
                                placeholder = { Text("Enter your name (e.g., Arjun)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SpiderPink400.copy(alpha = 0.75f),
                                    unfocusedBorderColor = tokens.glassBorder,
                                    focusedContainerColor = Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.04f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = if (tokens.isDark) 0.32f else 0.03f),
                                    focusedTextColor = tokens.inkPrimary,
                                    unfocusedTextColor = tokens.inkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("user_name_input")
                            )
                        }

                        else -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SpiderTeal400.copy(alpha = 0.16f))
                                        .border(1.dp, SpiderTeal400.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SmartToy,
                                        contentDescription = null,
                                        tint = SpiderTeal400,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Name your AI companion",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = tokens.inkPrimary
                                    )
                                    Text(
                                        text = "HUD & CHAT HEADER TITLE",
                                        fontFamily = ShareTechMonoFontFamily,
                                        fontSize = 9.sp,
                                        letterSpacing = 1.8.sp,
                                        color = tokens.tealText
                                    )
                                }
                            }
                            Spacer(Modifier.height(16.dp))
                            OutlinedTextField(
                                value = assistantName,
                                onValueChange = { assistantName = it.take(50) },
                                placeholder = { Text("Spider AI") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SpiderTeal400.copy(alpha = 0.80f),
                                    unfocusedBorderColor = tokens.glassBorder,
                                    focusedContainerColor = Color.Black.copy(alpha = if (tokens.isDark) 0.42f else 0.04f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = if (tokens.isDark) 0.32f else 0.03f),
                                    focusedTextColor = tokens.inkPrimary,
                                    unfocusedTextColor = tokens.inkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("assistant_name_input")
                            )
                            Spacer(Modifier.height(12.dp))
                            MgNote(
                                text = "Gemini Voice, ElevenLabs TTS, aur Grok Realtime S2S — teeno voice engines Settings se kabhi bhi switch kar sakte ho.",
                                tone = ChipTone.EMERALD
                            )
                        }
                    }
                }
            }

            if (step > 0) {
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.05f else 0.65f))
                            .border(1.dp, tokens.glassBorder, CircleShape)
                            .clickable(enabled = step > 1) { step-- }
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (step > 1) tokens.inkPrimary else tokens.inkTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Back",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (step > 1) tokens.inkPrimary else tokens.inkTertiary
                        )
                    }
                    AccentGradientButton(
                        text = if (step == 1) "Continue" else "Start Companion",
                        onClick = {
                            if (step == 1) {
                                step = 2
                            } else {
                                onFinishOnboarding(
                                    userName.trim(),
                                    assistantName.trim().ifBlank { "Spider AI" }
                                )
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_continue_button")
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(30.dp))
            Text(
                text = "THINK • CREATE • EVOLVE",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 2.8.sp,
                color = tokens.inkTertiary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StepChip(
    index: Int,
    label: String,
    activeStep: Int,
    accent: Color
) {
    val tokens = LocalSpiderTokens.current
    val done = activeStep > index
    val active = activeStep == index
    val bg = when {
        done -> SpiderEmerald500.copy(alpha = 0.16f)
        active -> accent.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = if (tokens.isDark) 0.03f else 0.45f)
    }
    val border = when {
        done -> SpiderEmerald400.copy(alpha = 0.45f)
        active -> accent.copy(alpha = 0.55f)
        else -> tokens.glassBorder
    }
    val textColor = when {
        done -> tokens.emeraldText
        active -> tokens.inkPrimary
        else -> tokens.inkTertiary
    }
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (done) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Completed",
                tint = tokens.emeraldText,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = label.uppercase(),
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.4.sp,
            color = textColor,
            maxLines = 1
        )
    }
}
