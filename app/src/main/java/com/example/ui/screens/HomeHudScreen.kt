package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.OrbState
import com.example.data.UserSettings
import com.example.ui.components.ChipTone
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgChip
import com.example.ui.components.SpiderLogoBadge
import com.example.ui.components.SpiderOrbCanvas
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.SpiderCyan200
import com.example.ui.theme.SpiderCyan500
import com.example.ui.theme.SpiderEmerald300
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderEmerald500
import com.example.ui.theme.SpiderLime400
import com.example.ui.theme.SpiderTeal200
import com.example.ui.theme.SpiderTeal400
import com.example.ui.theme.SpiderViolet500

@Composable
fun HomeHudScreen(
    assistantName: String,
    orbState: OrbState,
    audioLevel: Float,
    statusLine: String,
    providerChipText: String,
    providerReady: Boolean,
    isSessionActive: Boolean,
    hasPendingNoticeDot: Boolean,
    volume: Float,
    isMuted: Boolean,
    settings: UserSettings,
    onToggleVoice: () -> Unit,
    onQuickSend: (String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVoiceSettings: () -> Unit,
    onPermissionDenied: () -> Unit
) {
    val tokens = LocalSpiderTokens.current
    val context = LocalContext.current
    var showQuickInput by remember { mutableStateOf(false) }
    var showVolumePopup by remember { mutableStateOf(false) }
    var quickText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleVoice() else onPermissionDenied()
    }

    val infinite = rememberInfiniteTransition(label = "hudPulse")
    val ringScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Restart),
        label = "pingScale"
    )
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(tween(1150), RepeatMode.Restart),
        label = "pingAlpha"
    )
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val statusDotColor = when (orbState) {
        OrbState.LISTENING -> SpiderEmerald400
        OrbState.PROCESSING -> SpiderCyan200
        OrbState.SPEAKING -> SpiderLime400
        OrbState.RECONNECTING -> SpiderAmber400
        OrbState.IDLE -> SpiderEmerald400.copy(alpha = 0.72f)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MagicGlassBackdrop()

        // Full-bleed living Fibonacci particle sphere orb behind everything
        SpiderOrbCanvas(
            orbState = orbState,
            audioLevel = audioLevel,
            settings = settings,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpiderLogoBadge(
                    size = 42.dp,
                    cornerRadius = 12.dp,
                    borderColor = tokens.accentBorder,
                    glowColor = tokens.accentGlow
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = assistantName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.8.sp,
                        color = tokens.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "THINK // CREATE // EVOLVE",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 2.1.sp,
                        color = tokens.tealText.copy(alpha = 0.72f),
                        maxLines = 1
                    )
                }

                // Chat button (48dp round glass)
                Box {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.05f else 0.72f))
                            .border(1.dp, tokens.accentBorder.copy(alpha = 0.55f), CircleShape)
                            .testTag("home_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forum,
                            contentDescription = "Open chat",
                            tint = tokens.inkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (hasPendingNoticeDot) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(SpiderAmber400)
                                .border(1.5.dp, tokens.stageBg, CircleShape)
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Settings button (48dp round glass)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (tokens.isDark) 0.05f else 0.72f))
                        .border(1.dp, tokens.accentBorder.copy(alpha = 0.55f), CircleShape)
                        .testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Open settings",
                        tint = tokens.inkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Honest active provider status chip
            Box(
                modifier = Modifier
                    .clickable(onClick = onOpenVoiceSettings)
                    .padding(vertical = 2.dp)
                    .testTag("home_provider_chip")
            ) {
                MgChip(
                    text = providerChipText,
                    tone = when {
                        !providerReady -> ChipTone.AMBER
                        providerChipText.contains("GROK") -> ChipTone.CYAN
                        providerChipText.contains("EL") -> ChipTone.EMERALD
                        else -> ChipTone.TEAL
                    }
                )
            }

            Spacer(Modifier.weight(1f))

            // Hero Title beneath orb
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Text(
                    text = assistantName.uppercase(),
                    style = TextStyle(
                        fontFamily = RajdhaniFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        letterSpacing = 9.sp,
                        brush = Brush.horizontalGradient(
                            if (tokens.isDark) listOf(SpiderTeal200, Color.White, SpiderEmerald300)
                            else listOf(tokens.tealText, tokens.inkPrimary, tokens.emeraldText)
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, SpiderTeal400.copy(alpha = 0.58f), Color.Transparent)
                            )
                        )
                )
            }

            Spacer(Modifier.height(22.dp))

            // Floating Volume Slider Popup
            AnimatedVisibility(
                visible = showVolumePopup,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tokens.popupBg.copy(alpha = 0.96f))
                        .border(1.dp, tokens.accentBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onToggleMute) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = if (isMuted) "Unmute" else "Mute",
                            tint = if (isMuted) tokens.inkTertiary else tokens.emeraldText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Slider(
                        value = if (isMuted) 0f else volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = SpiderEmerald400,
                            activeTrackColor = SpiderEmerald400,
                            inactiveTrackColor = tokens.glassBorder
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Floating Quick-Text Pill above Voice Bar
            AnimatedVisibility(
                visible = showQuickInput,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 12.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = if (tokens.isDark) 0.72f else 0.08f))
                        .border(1.dp, tokens.accentBorder, CircleShape)
                        .padding(start = 18.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (quickText.isEmpty()) {
                            Text(
                                text = "Ask $assistantName…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkTertiary
                            )
                        }
                        BasicTextField(
                            value = quickText,
                            onValueChange = { quickText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.inkPrimary),
                            cursorBrush = SolidColor(tokens.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (quickText.isNotBlank()) {
                                        onQuickSend(quickText)
                                        quickText = ""
                                        showQuickInput = false
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_text_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            if (quickText.isNotBlank()) {
                                onQuickSend(quickText)
                                quickText = ""
                                showQuickInput = false
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(tokens.accent, tokens.accentPartner)))
                            .testTag("quick_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send quick message",
                            tint = Color(0xFF02080B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Canonical dark-glass Voice Control Pill Bar
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 18.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 24.dp,
                        shape = CircleShape,
                        ambientColor = SpiderViolet500.copy(alpha = 0.22f),
                        spotColor = SpiderTeal400.copy(alpha = 0.18f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(tokens.glassFillTop, tokens.glassFillBottom)
                        )
                    )
                    .border(1.dp, tokens.accentBorder.copy(alpha = 0.50f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Plus button toggles quick-text pill
                IconButton(
                    onClick = {
                        showVolumePopup = false
                        showQuickInput = !showQuickInput
                    },
                    modifier = Modifier.testTag("home_plus_button")
                ) {
                    Icon(
                        imageVector = if (showQuickInput) Icons.Rounded.Close else Icons.Rounded.Add,
                        contentDescription = if (showQuickInput) "Close quick input" else "Quick message",
                        tint = tokens.tealText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // 56dp glowing gradient Mic button with ping rings when listening
                Box(contentAlignment = Alignment.Center) {
                    if (orbState == OrbState.LISTENING || isSessionActive) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .scale(ringScale)
                                .alpha(ringAlpha)
                                .border(2.dp, SpiderEmerald400, CircleShape)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(
                                elevation = 18.dp,
                                shape = CircleShape,
                                ambientColor = SpiderEmerald400,
                                spotColor = SpiderEmerald400
                            )
                            .clip(CircleShape)
                            .background(
                                if (isSessionActive) {
                                    Brush.linearGradient(listOf(SpiderEmerald300, SpiderTeal400))
                                } else {
                                    Brush.linearGradient(listOf(SpiderEmerald400, SpiderTeal400, SpiderCyan500))
                                }
                            )
                            .then(
                                if (isSessionActive) Modifier.border(2.dp, SpiderEmerald300.copy(alpha = 0.7f), CircleShape)
                                else Modifier
                            )
                            .clickable {
                                showVolumePopup = false
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted || isSessionActive) {
                                    onToggleVoice()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                            .testTag("home_mic_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            orbState == OrbState.RECONNECTING -> CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color(0xFF02080B),
                                strokeWidth = 2.5.dp
                            )
                            isSessionActive -> Icon(
                                imageVector = Icons.Rounded.MicOff,
                                contentDescription = "Stop voice session",
                                tint = Color(0xFF02080B),
                                modifier = Modifier.size(24.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Start voice session",
                                tint = Color(0xFF02080B),
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }

                // Two-line status readout
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.5.dp)
                                .alpha(if (orbState == OrbState.IDLE) 1f else dotAlpha)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Text(
                            text = statusLine,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            letterSpacing = 1.8.sp,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = providerChipText,
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 2.0.sp,
                        color = tokens.tealText.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Speaker button opens volume popup
                IconButton(
                    onClick = {
                        showQuickInput = false
                        showVolumePopup = !showVolumePopup
                    },
                    modifier = Modifier.testTag("home_speaker_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Audio volume",
                        tint = if (isMuted) tokens.inkTertiary else tokens.emeraldText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
