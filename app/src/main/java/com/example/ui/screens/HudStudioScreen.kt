package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OrbState
import com.example.data.UserSettings
import com.example.ui.components.AccentGradientButton
import com.example.ui.components.ChipTone
import com.example.ui.components.GlassCard
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgChip
import com.example.ui.components.MgSection
import com.example.ui.components.MgSegmented
import com.example.ui.components.SpiderOrbCanvas
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderHudStudioBg
import com.example.ui.theme.parseHexColor

private val SwatchPalette = listOf(
    "#060e0c", "#010407", "#0f172a", "#140a1f",
    "#2dd4bf", "#34d399", "#22d3ee", "#5eead4",
    "#8b5cf6", "#ec4899", "#fbbf24", "#f43f5e", "#c8d2d7", "#a3e635"
)

@Composable
fun HudStudioScreen(
    initialSettings: UserSettings,
    onSave: (UserSettings) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val tokens = LocalSpiderTokens.current
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }
    var previewState by remember { mutableStateOf(OrbState.IDLE) }
    var activeColorSlot by remember { mutableStateOf("Glow") }

    val colorWells = listOf(
        "BG" to draft.hudBgHex,
        "Glow" to draft.hudGlowHex,
        "Glow 2" to draft.hudGlow2Hex,
        "Ring" to draft.hudRingHex,
        "Voice" to draft.hudVoiceHex,
        "Dots" to draft.hudParticlesHex,
        "Gold" to draft.hudTextHex
    )

    Box(modifier = Modifier.fillMaxSize()) {
        MagicGlassBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = tokens.inkPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My HUD Studio",
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.inkPrimary
                    )
                    Text(
                        text = "PRESET: ${draft.hudPreset.uppercase()} • LIVE PREVIEW",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.8.sp,
                        color = tokens.tealText.copy(alpha = 0.78f)
                    )
                }
                IconButton(
                    onClick = {
                        draft = draft.copy(
                            hudPreset = "spider_core",
                            hudBgHex = "#060e0c",
                            hudGlowHex = "#2dd4bf",
                            hudGlow2Hex = "#8b5cf6",
                            hudRingHex = "#c8d2d7",
                            hudVoiceHex = "#34d399",
                            hudParticlesHex = "#5eead4",
                            hudTextHex = "#fbbf24",
                            hudSizeDp = 52.0,
                            hudOpacity = 1.0,
                            hudGlowIntensity = 0.45,
                            hudSpeed = 1.0,
                            hudShowStatusRing = true,
                            hudShowBorder = false,
                            hudShowOrbitalRings = false,
                            hudRingCount = 2L,
                            hudRingThickness = 1.0,
                            hudParticleDensity = 7L,
                            hudParticleBrightness = 0.6
                        )
                    }
                ) {
                    Icon(Icons.Rounded.Refresh, "Reset HUD defaults", tint = tokens.inkSecondary)
                }
            }

            // Live orb preview canvas
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(parseHexColor(draft.hudBgHex, SpiderHudStudioBg))
                    .border(1.dp, tokens.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                contentAlignment = Alignment.Center
            ) {
                SpiderOrbCanvas(
                    orbState = previewState,
                    audioLevel = if (previewState == OrbState.SPEAKING) 0.55f else if (previewState == OrbState.LISTENING) 0.35f else 0f,
                    settings = draft,
                    modifier = Modifier.fillMaxSize()
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        OrbState.IDLE to "Idle",
                        OrbState.LISTENING to "Listen",
                        OrbState.PROCESSING to "Think",
                        OrbState.SPEAKING to "Speak"
                    ).forEach { (st, lbl) ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { previewState = st }
                        ) {
                            MgChip(
                                text = lbl,
                                tone = if (previewState == st) ChipTone.EMERALD else ChipTone.TEAL
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MgSection("7 Color Wells")
                GlassCard {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(colorWells) { (label, hex) ->
                            val selected = activeColorSlot == label
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { activeColorSlot = label }
                                    .padding(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(hex, SpiderEmerald400))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else tokens.glassBorder,
                                            shape = CircleShape
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = label.uppercase(),
                                    fontFamily = ShareTechMonoFontFamily,
                                    fontSize = 8.sp,
                                    color = if (selected) tokens.tealText else tokens.inkSecondary
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "PICK COLOR FOR ${activeColorSlot.uppercase()}",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.6.sp,
                        color = tokens.inkTertiary
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SwatchPalette) { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex, SpiderEmerald400))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .clickable {
                                        draft = when (activeColorSlot) {
                                            "BG" -> draft.copy(hudBgHex = hex)
                                            "Glow" -> draft.copy(hudGlowHex = hex)
                                            "Glow 2" -> draft.copy(hudGlow2Hex = hex)
                                            "Ring" -> draft.copy(hudRingHex = hex)
                                            "Voice" -> draft.copy(hudVoiceHex = hex)
                                            "Dots" -> draft.copy(hudParticlesHex = hex)
                                            else -> draft.copy(hudTextHex = hex)
                                        }
                                    }
                            )
                        }
                    }
                }

                MgSection("Dimensions & Motion")
                GlassCard(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioSlider("Size (dp)", draft.hudSizeDp.toFloat(), 24f..120f, "${draft.hudSizeDp.toInt()} dp") {
                        draft = draft.copy(hudSizeDp = it.toDouble())
                    }
                    StudioSlider("Opacity", draft.hudOpacity.toFloat(), 0.2f..1.0f, "${(draft.hudOpacity * 100).toInt()}%") {
                        draft = draft.copy(hudOpacity = it.toDouble())
                    }
                    StudioSlider("Glow Intensity", draft.hudGlowIntensity.toFloat(), 0.1f..1.0f, String.format("%.2f", draft.hudGlowIntensity)) {
                        draft = draft.copy(hudGlowIntensity = it.toDouble())
                    }
                    StudioSlider("Animation Speed", draft.hudSpeed.toFloat(), 0.2f..2.5f, String.format("%.1fx", draft.hudSpeed)) {
                        draft = draft.copy(hudSpeed = it.toDouble())
                    }
                }

                MgSection("Elements & Rings")
                GlassCard(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudioToggle("Status Ring", draft.hudShowStatusRing) {
                        draft = draft.copy(hudShowStatusRing = it)
                    }
                    StudioToggle("Outer Border", draft.hudShowBorder) {
                        draft = draft.copy(hudShowBorder = it)
                    }
                    StudioToggle("Show Orbital Rings", draft.hudShowOrbitalRings) {
                        draft = draft.copy(hudShowOrbitalRings = it)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "RING COUNT",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 9.sp,
                        letterSpacing = 1.6.sp,
                        color = tokens.inkSecondary
                    )
                    MgSegmented(
                        options = listOf("1", "2", "3"),
                        selectedIndex = (draft.hudRingCount.toInt() - 1).coerceIn(0, 2),
                        onSelect = { idx -> draft = draft.copy(hudRingCount = (idx + 1).toLong()) }
                    )
                    StudioSlider("Ring Thickness", draft.hudRingThickness.toFloat(), 0.5f..4.0f, String.format("%.1fpx", draft.hudRingThickness)) {
                        draft = draft.copy(hudRingThickness = it.toDouble())
                    }
                    StudioSlider("Particle Density", draft.hudParticleDensity.toFloat(), 1f..10f, "${draft.hudParticleDensity}/10") {
                        draft = draft.copy(hudParticleDensity = it.toLong())
                    }
                    StudioSlider("Particle Brightness", draft.hudParticleBrightness.toFloat(), 0.2f..1.0f, "${(draft.hudParticleBrightness * 100).toInt()}%") {
                        draft = draft.copy(hudParticleBrightness = it.toDouble())
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                AccentGradientButton(
                    text = "Save HUD to Cloud",
                    onClick = {
                        onSave(draft)
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hud_studio_save_button")
                )
            }
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    onChange: (Float) -> Unit
) {
    val tokens = LocalSpiderTokens.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label.uppercase(),
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                color = tokens.inkSecondary
            )
            Text(
                text = readout,
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.emeraldText
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SpiderEmerald400,
                activeTrackColor = SpiderEmerald400,
                inactiveTrackColor = tokens.glassBorder
            )
        )
    }
}

@Composable
private fun StudioToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalSpiderTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, color = tokens.inkPrimary)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF02080B),
                checkedTrackColor = SpiderEmerald400
            )
        )
    }
}

@Composable
private fun GlassCard(
    verticalArrangement: Arrangement.Vertical,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    GlassCard {
        Column(verticalArrangement = verticalArrangement, content = content)
    }
}
