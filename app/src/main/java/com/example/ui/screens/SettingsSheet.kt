package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ThirdPartyKeyState
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.data.VoiceGender
import com.example.data.VoiceProfileSpec
import com.example.data.VoiceProvider
import com.example.ui.components.AccentGradientButton
import com.example.ui.components.ChipTone
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassHairline
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgChip
import com.example.ui.components.MgNote
import com.example.ui.components.MgRow
import com.example.ui.components.MgSection
import com.example.ui.components.MgSegmented
import com.example.ui.components.WaveBars
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAccents
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.SpiderCyan400
import com.example.ui.theme.SpiderCyan700
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderIndigo600
import com.example.ui.theme.SpiderPink400
import com.example.ui.theme.SpiderRose400
import com.example.ui.theme.SpiderTeal300
import com.example.ui.theme.SpiderViolet500

enum class SettingsPage {
    HOME, VOICE, APPEARANCE, HUD_STUDIO, ACCOUNT
}

@Composable
fun SettingsScreen(
    initialPage: SettingsPage = SettingsPage.HOME,
    userEmail: String,
    profile: UserProfile?,
    settings: UserSettings,
    thirdPartyKeys: ThirdPartyKeyState,
    providerChipText: String,
    providerReady: Boolean,
    previewingVoiceId: String?,
    isTestingKey: Boolean,
    voicesForProvider: (VoiceProvider) -> List<VoiceProfileSpec>,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewVoice: (VoiceProfileSpec) -> Unit,
    onTestElevenLabsKey: (String) -> Unit,
    onClearElevenLabsKey: () -> Unit,
    onTestGrokKey: (String) -> Unit,
    onClearGrokKey: () -> Unit,
    onReopenOnboarding: () -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit
) {
    var page by remember(initialPage) { mutableStateOf(initialPage) }

    BackHandler {
        if (page == SettingsPage.HOME) onClose() else page = SettingsPage.HOME
    }

    if (page == SettingsPage.HUD_STUDIO) {
        HudStudioScreen(
            initialSettings = settings,
            onSave = { updated -> onUpdateSettings { updated } },
            onBack = { page = SettingsPage.HOME }
        )
        return
    }

    val tokens = LocalSpiderTokens.current

    Box(modifier = Modifier.fillMaxSize()) {
        MagicGlassBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (page == SettingsPage.HOME) onClose() else page = SettingsPage.HOME },
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = tokens.inkPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (page) {
                            SettingsPage.HOME -> "Settings"
                            SettingsPage.VOICE -> "Voice & Audio"
                            SettingsPage.APPEARANCE -> "Appearance"
                            SettingsPage.ACCOUNT -> "Account & Sync"
                            SettingsPage.HUD_STUDIO -> "My HUD Studio"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = when (page) {
                            SettingsPage.HOME -> "MAGIC GLASS CONTROL CENTER"
                            SettingsPage.VOICE -> "ONE CANONICAL VOICE PAGE"
                            SettingsPage.APPEARANCE -> "THEME • ACCENTS • MOTION"
                            SettingsPage.ACCOUNT -> "GOOGLE AUTH • FIRESTORE"
                            SettingsPage.HUD_STUDIO -> "ORB CUSTOMIZER"
                        },
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 2.0.sp,
                        color = tokens.tealText.copy(alpha = 0.72f)
                    )
                }
            }
            GlassHairline(tint = tokens.hairline)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (page) {
                    SettingsPage.HOME -> {
                        MgSection("Core Modules")
                        GlassCard(contentPadding = 12.dp) {
                            MgRow(
                                icon = Icons.Rounded.RecordVoiceOver,
                                title = "Voice & Audio",
                                subtitle = "Gemini Voice, ElevenLabs TTS & Grok S2S",
                                iconTint = SpiderTeal300,
                                onClick = { page = SettingsPage.VOICE },
                                trailing = {
                                    MgChip(
                                        text = providerChipText,
                                        tone = if (providerReady) ChipTone.EMERALD else ChipTone.AMBER
                                    )
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.inkTertiary)
                                }
                            )
                            GlassHairline(modifier = Modifier.padding(vertical = 4.dp), tint = tokens.hairline)
                            MgRow(
                                icon = Icons.Rounded.Palette,
                                title = "Appearance",
                                subtitle = "${settings.themeMode} • ${settings.accentId.replaceFirstChar { it.uppercase() }} accent",
                                iconTint = SpiderViolet500,
                                onClick = { page = SettingsPage.APPEARANCE },
                                trailing = {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.inkTertiary)
                                }
                            )
                            GlassHairline(modifier = Modifier.padding(vertical = 4.dp), tint = tokens.hairline)
                            MgRow(
                                icon = Icons.Rounded.AutoFixHigh,
                                title = "My HUD Studio",
                                subtitle = "Live orb palette, size, rings & particle density",
                                iconTint = SpiderEmerald400,
                                onClick = { page = SettingsPage.HUD_STUDIO },
                                trailing = {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.inkTertiary)
                                }
                            )
                        }

                        MgSection("Cloud & Identity")
                        GlassCard(contentPadding = 12.dp) {
                            MgRow(
                                icon = Icons.Rounded.AccountCircle,
                                title = profile?.displayName?.ifBlank { "Google Account" } ?: "Google Account",
                                subtitle = userEmail.ifBlank { "Signed in with Google" },
                                iconTint = SpiderCyan400,
                                onClick = { page = SettingsPage.ACCOUNT },
                                trailing = {
                                    MgChip("SYNCED", ChipTone.TEAL)
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = tokens.inkTertiary)
                                }
                            )
                        }
                    }

                    SettingsPage.VOICE -> VoiceAudioPage(
                        settings = settings,
                        keys = thirdPartyKeys,
                        providerChipText = providerChipText,
                        providerReady = providerReady,
                        previewingVoiceId = previewingVoiceId,
                        isTestingKey = isTestingKey,
                        voicesForProvider = voicesForProvider,
                        onUpdateSettings = onUpdateSettings,
                        onPreviewVoice = onPreviewVoice,
                        onTestElevenLabsKey = onTestElevenLabsKey,
                        onClearElevenLabsKey = onClearElevenLabsKey,
                        onTestGrokKey = onTestGrokKey,
                        onClearGrokKey = onClearGrokKey
                    )

                    SettingsPage.APPEARANCE -> AppearancePage(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )

                    SettingsPage.ACCOUNT -> AccountPage(
                        userEmail = userEmail,
                        profile = profile,
                        onReopenOnboarding = onReopenOnboarding,
                        onSignOut = onSignOut
                    )

                    SettingsPage.HUD_STUDIO -> Unit
                }
            }
        }
    }
}

@Composable
private fun VoiceAudioPage(
    settings: UserSettings,
    keys: ThirdPartyKeyState,
    providerChipText: String,
    providerReady: Boolean,
    previewingVoiceId: String?,
    isTestingKey: Boolean,
    voicesForProvider: (VoiceProvider) -> List<VoiceProfileSpec>,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onPreviewVoice: (VoiceProfileSpec) -> Unit,
    onTestElevenLabsKey: (String) -> Unit,
    onClearElevenLabsKey: () -> Unit,
    onTestGrokKey: (String) -> Unit,
    onClearGrokKey: () -> Unit
) {
    val tokens = LocalSpiderTokens.current
    val provider = VoiceProvider.fromRaw(settings.voiceProvider)
    val gender = VoiceGender.fromRaw(settings.voiceGender)
    val providers = listOf(VoiceProvider.GEMINI, VoiceProvider.ELEVENLABS, VoiceProvider.GROK)

    var elInput by remember(keys.elevenLabsKey) { mutableStateOf(keys.elevenLabsKey) }
    var grokInput by remember(keys.grokKey) { mutableStateOf(keys.grokKey) }
    var showKey by remember { mutableStateOf(false) }

    MgSection("Voice Provider")
    GlassCard {
        MgSegmented(
            options = listOf("Gemini Voice", "ElevenLabs TTS", "Grok S2S"),
            selectedIndex = providers.indexOf(provider).coerceAtLeast(0),
            onSelect = { idx ->
                onUpdateSettings { it.copy(voiceProvider = providers[idx].name) }
            }
        )
        Spacer(Modifier.height(12.dp))
        MgRow(
            icon = Icons.Rounded.GraphicEq,
            title = "Active Engine",
            subtitle = provider.label,
            iconTint = if (providerReady) SpiderEmerald400 else SpiderAmber400,
            trailing = {
                MgChip(
                    text = providerChipText,
                    tone = when {
                        !providerReady -> ChipTone.AMBER
                        provider == VoiceProvider.GROK -> ChipTone.CYAN
                        provider == VoiceProvider.ELEVENLABS -> ChipTone.EMERALD
                        else -> ChipTone.TEAL
                    }
                )
            }
        )
        Spacer(Modifier.height(10.dp))
        MgNote(
            text = when (provider) {
                VoiceProvider.GEMINI -> "Gemini Voice built-in hai — koi API key nahi chahiye! Speech capture + Gemini 4 Hydrogen + Gemini 3.1 Flash TTS seedha kaam karta hai."
                VoiceProvider.ELEVENLABS -> "ElevenLabs ultra-expressive neural TTS (eleven_multilingual_v2). Apni API key neeche verify karein — key sirf aapke phone par rahegi."
                VoiceProvider.GROK -> "xAI Grok Realtime Speech-to-Speech (wss://api.x.ai/v1/realtime?model=grok-voice-latest). Low-latency bidirectional voice ke liye xAI key add karein."
            },
            tone = when (provider) {
                VoiceProvider.GEMINI -> ChipTone.TEAL
                VoiceProvider.ELEVENLABS -> ChipTone.ROSE
                VoiceProvider.GROK -> ChipTone.CYAN
            }
        )

        if (provider == VoiceProvider.ELEVENLABS) {
            Spacer(Modifier.height(14.dp))
            ApiKeyConnectBox(
                label = "ElevenLabs API Key",
                value = elInput,
                onValueChange = { elInput = it },
                showKey = showKey,
                onToggleShow = { showKey = !showKey },
                verified = keys.elevenLabsVerified,
                statusMessage = keys.elevenLabsStatusMessage,
                isTesting = isTestingKey,
                onConnect = { onTestElevenLabsKey(elInput) },
                onClear = {
                    elInput = ""
                    onClearElevenLabsKey()
                }
            )
        } else if (provider == VoiceProvider.GROK) {
            Spacer(Modifier.height(14.dp))
            ApiKeyConnectBox(
                label = "xAI Grok API Key",
                value = grokInput,
                onValueChange = { grokInput = it },
                showKey = showKey,
                onToggleShow = { showKey = !showKey },
                verified = keys.grokVerified,
                statusMessage = keys.grokStatusMessage,
                isTesting = isTestingKey,
                onConnect = { onTestGrokKey(grokInput) },
                onClear = {
                    grokInput = ""
                    onClearGrokKey()
                }
            )
        }
    }

    MgSection("Voice Profile")
    MgSegmented(
        options = listOf("Male", "Female"),
        selectedIndex = if (gender == VoiceGender.MALE) 0 else 1,
        onSelect = { idx ->
            onUpdateSettings {
                it.copy(voiceGender = if (idx == 0) VoiceGender.MALE.name else VoiceGender.FEMALE.name)
            }
        }
    )

    val filteredVoices = voicesForProvider(provider).filter { it.gender == gender }
        .ifEmpty { voicesForProvider(provider) }

    val selectedId = when (provider) {
        VoiceProvider.GEMINI -> settings.selectedVoiceId
        VoiceProvider.ELEVENLABS -> settings.elevenLabsVoiceId
        VoiceProvider.GROK -> settings.grokVoiceName
    }

    val infinite = rememberInfiniteTransition(label = "aura")
    val auraGlow by infinite.animateFloat(
        initialValue = 10f,
        targetValue = 24f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "auraBlur"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        filteredVoices.forEach { voice ->
            val isSelected = voice.id == selectedId
            val isPlaying = previewingVoiceId == voice.id
            val shape = RoundedCornerShape(16.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSelected) Modifier.shadow(
                            elevation = auraGlow.dp,
                            shape = shape,
                            ambientColor = SpiderViolet500.copy(alpha = 0.55f),
                            spotColor = SpiderViolet500.copy(alpha = 0.55f)
                        ) else Modifier
                    )
                    .clip(shape)
                    .background(
                        if (isSelected) SpiderTeal300.copy(alpha = 0.11f)
                        else Color.White.copy(alpha = if (tokens.isDark) 0.045f else 0.72f)
                    )
                    .border(
                        1.dp,
                        if (isSelected) SpiderTeal300.copy(alpha = 0.58f) else tokens.glassBorder,
                        shape
                    )
                    .clickable {
                        onUpdateSettings { s ->
                            when (provider) {
                                VoiceProvider.GEMINI -> s.copy(selectedVoiceId = voice.id)
                                VoiceProvider.ELEVENLABS -> s.copy(elevenLabsVoiceId = voice.id)
                                VoiceProvider.GROK -> s.copy(grokVoiceName = voice.id)
                            }
                        }
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (voice.gender == VoiceGender.MALE) {
                                Brush.linearGradient(listOf(SpiderCyan700.copy(alpha = 0.65f), SpiderIndigo600.copy(alpha = 0.65f)))
                            } else {
                                Brush.linearGradient(listOf(SpiderPink400.copy(alpha = 0.50f), SpiderAmber400.copy(alpha = 0.45f)))
                            }
                        )
                        .border(
                            1.dp,
                            if (voice.gender == VoiceGender.MALE) SpiderCyan400.copy(alpha = 0.35f) else SpiderPink400.copy(alpha = 0.35f),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = voice.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary
                        )
                        Text(
                            text = voice.hindiName,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.inkTertiary
                        )
                    }
                    Text(
                        text = voice.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.tealText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = voice.description,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = tokens.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MgChip(
                            text = if (voice.supportsLive) "Live ✓" else "Live: n/a",
                            tone = if (voice.supportsLive) ChipTone.EMERALD else ChipTone.AMBER
                        )
                        if (voice.supportsTts) {
                            MgChip(text = "TTS ✓", tone = ChipTone.TEAL)
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = { onPreviewVoice(voice) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.08f else 0.72f))
                            .border(1.dp, tokens.glassBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Stop preview" else "Preview ${voice.name}",
                            tint = tokens.tealText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (isPlaying) {
                        Spacer(Modifier.height(4.dp))
                        WaveBars(color = tokens.tealText)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiKeyConnectBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    showKey: Boolean,
    onToggleShow: () -> Unit,
    verified: Boolean,
    statusMessage: String,
    isTesting: Boolean,
    onConnect: () -> Unit,
    onClear: () -> Unit
) {
    val tokens = LocalSpiderTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Key, null, tint = tokens.amberText, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                IconButton(onClick = onToggleShow) {
                    Icon(
                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle key visibility",
                        tint = tokens.inkSecondary
                    )
                }
            },
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = tokens.accent,
                unfocusedBorderColor = tokens.glassBorder,
                focusedTextColor = tokens.inkPrimary,
                unfocusedTextColor = tokens.inkPrimary
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (statusMessage.isNotBlank()) {
            MgNote(
                text = statusMessage,
                tone = if (verified) ChipTone.EMERALD else ChipTone.ROSE
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentGradientButton(
                text = if (isTesting) "Testing…" else "Connect & Test",
                enabled = !isTesting && value.isNotBlank(),
                onClick = onConnect,
                modifier = Modifier.weight(1f)
            )
            if (isTesting) {
                CircularProgressIndicator(Modifier.size(22.dp), color = tokens.accent, strokeWidth = 2.dp)
            }
            if (value.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .border(1.dp, SpiderRose400.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onClear)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelLarge, color = tokens.roseText)
                }
            }
        }
    }
}

@Composable
private fun AppearancePage(
    settings: UserSettings,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit
) {
    val tokens = LocalSpiderTokens.current
    val themes = listOf("DARK", "LIGHT", "SYSTEM")
    val anims = listOf("OFF", "LOW", "FULL")

    MgSection("Theme")
    GlassCard {
        MgSegmented(
            options = listOf("Dark", "Light", "System"),
            selectedIndex = themes.indexOf(settings.themeMode.uppercase()).coerceAtLeast(0),
            onSelect = { idx -> onUpdateSettings { it.copy(themeMode = themes[idx]) } }
        )
        Spacer(Modifier.height(10.dp))
        MgNote(
            text = "Light theme switches Spider AI into Porcelain Liquid-Glass across every screen from one source of truth.",
            tone = ChipTone.TEAL
        )
    }

    MgSection("6 Accents")
    GlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SpiderAccents.forEach { acc ->
                val selected = acc.id == settings.accentId
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onUpdateSettings { it.copy(accentId = acc.id) } }
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(acc.primary, acc.partner)))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.Transparent,
                                shape = CircleShape
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = acc.label.take(4).uppercase(),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 7.5.sp,
                        color = if (selected) tokens.inkPrimary else tokens.inkTertiary
                    )
                }
            }
        }
    }

    MgSection("Text Scale & Motion")
    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TEXT SIZE", fontFamily = ShareTechMonoFontFamily, fontSize = 9.5.sp, color = tokens.inkSecondary)
            Text(String.format("%.2fx", settings.fontScale), fontFamily = ShareTechMonoFontFamily, fontSize = 9.5.sp, color = tokens.emeraldText)
        }
        Slider(
            value = settings.fontScale.toFloat().coerceIn(0.85f, 1.25f),
            onValueChange = { onUpdateSettings { s -> s.copy(fontScale = it.toDouble()) } },
            valueRange = 0.85f..1.25f,
            colors = SliderDefaults.colors(
                thumbColor = SpiderEmerald400,
                activeTrackColor = SpiderEmerald400
            )
        )
        Spacer(Modifier.height(8.dp))
        Text("ANIMATION LEVEL", fontFamily = ShareTechMonoFontFamily, fontSize = 9.5.sp, color = tokens.inkSecondary)
        Spacer(Modifier.height(6.dp))
        MgSegmented(
            options = listOf("Off", "Low", "Full"),
            selectedIndex = anims.indexOf(settings.animationLevel.uppercase()).coerceAtLeast(2),
            onSelect = { idx -> onUpdateSettings { it.copy(animationLevel = anims[idx]) } }
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Haptic feedback", style = MaterialTheme.typography.titleMedium, color = tokens.inkPrimary)
            Switch(
                checked = settings.hapticsEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(hapticsEnabled = it) } }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("System sound cues", style = MaterialTheme.typography.titleMedium, color = tokens.inkPrimary)
            Switch(
                checked = settings.soundEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(soundEnabled = it) } }
            )
        }
    }
}

@Composable
private fun AccountPage(
    userEmail: String,
    profile: UserProfile?,
    onReopenOnboarding: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalSpiderTokens.current
    MgSection("Google Identity")
    GlassCard {
        MgRow(
            icon = Icons.Rounded.AccountCircle,
            title = profile?.displayName?.ifBlank { "Spider User" } ?: "Spider User",
            subtitle = userEmail.ifBlank { "Authenticated via Google Sign-In" },
            iconTint = SpiderCyan400,
            trailing = { MgChip("ONLINE", ChipTone.EMERALD) }
        )
        Spacer(Modifier.height(8.dp))
        MgNote(
            text = "Companion: ${profile?.assistantName ?: "Spider AI"} • All conversations, theme settings, and HUD orb layouts sync automatically to your private Firestore space.",
            tone = ChipTone.TEAL
        )
        Spacer(Modifier.height(14.dp))
        AccentGradientButton(
            text = "Edit Names & Setup",
            onClick = onReopenOnboarding,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .background(SpiderRose400.copy(alpha = 0.14f))
                .border(1.dp, SpiderRose400.copy(alpha = 0.35f), CircleShape)
                .clickable(onClick = onSignOut)
                .testTag("settings_sign_out_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = tokens.roseText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", style = MaterialTheme.typography.labelLarge, color = tokens.roseText)
        }
    }
}
