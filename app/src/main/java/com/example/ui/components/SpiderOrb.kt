package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.data.OrbState
import com.example.data.UserSettings
import com.example.ui.theme.SpiderCyan400
import com.example.ui.theme.SpiderGold
import com.example.ui.theme.SpiderLime400
import com.example.ui.theme.SpiderOrbGreen
import com.example.ui.theme.SpiderOrange400
import com.example.ui.theme.SpiderTeal400
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.parseHexColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private data class OrbPoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val colorSlot: Int, // 0 = main, 1 = teal/accent, 2 = gold
    val baseSize: Float,
    val phase: Float
)

private data class OrbPalette(
    val main: Color,
    val accent: Color,
    val gold: Color,
    val dim: Float,
    val rotSpeed: Float,
    val breatheAmp: Float
)

@Composable
fun SpiderOrbCanvas(
    orbState: OrbState,
    audioLevel: Float,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val animationLevel = settings.animationLevel.uppercase()
    var frameTimeNs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(animationLevel) {
        if (animationLevel == "OFF") return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            frameTimeNs = now - start
        }
    }

    val isDefaultPalette = remember(
        settings.hudGlowHex,
        settings.hudVoiceHex,
        settings.hudParticlesHex,
        settings.hudTextHex
    ) {
        settings.hudGlowHex.equals("#2dd4bf", ignoreCase = true) &&
            settings.hudVoiceHex.equals("#34d399", ignoreCase = true) &&
            settings.hudParticlesHex.equals("#5eead4", ignoreCase = true) &&
            settings.hudTextHex.equals("#fbbf24", ignoreCase = true)
    }

    val palette = remember(orbState, isDefaultPalette, settings.hudVoiceHex, settings.hudParticlesHex, settings.hudTextHex) {
        val customMain = parseHexColor(settings.hudVoiceHex, SpiderOrbGreen)
        val customTeal = parseHexColor(settings.hudParticlesHex, SpiderTeal400)
        val customGold = parseHexColor(settings.hudTextHex, SpiderGold)
        when (orbState) {
            OrbState.IDLE -> OrbPalette(
                main = if (isDefaultPalette) SpiderOrbGreen else customMain,
                accent = if (isDefaultPalette) SpiderTeal400 else customTeal,
                gold = if (isDefaultPalette) SpiderGold else customGold,
                dim = 0.56f,
                rotSpeed = 0.42f,
                breatheAmp = 0.015f
            )
            OrbState.LISTENING -> OrbPalette(
                main = if (isDefaultPalette) SpiderOrbGreen else customMain,
                accent = if (isDefaultPalette) SpiderTeal400 else customTeal,
                gold = if (isDefaultPalette) SpiderGold else customGold,
                dim = 1.0f,
                rotSpeed = 1.5f,
                breatheAmp = 0.032f
            )
            OrbState.PROCESSING -> OrbPalette(
                main = SpiderCyan400,
                accent = SpiderCyan400,
                gold = SpiderTeal400,
                dim = 0.95f,
                rotSpeed = 1.15f,
                breatheAmp = 0.024f
            )
            OrbState.SPEAKING -> OrbPalette(
                main = SpiderLime400,
                accent = SpiderTeal400,
                gold = SpiderGold,
                dim = 1.0f,
                rotSpeed = 2.1f,
                breatheAmp = 0.044f
            )
            OrbState.RECONNECTING -> OrbPalette(
                main = SpiderAmber400,
                accent = SpiderTeal400,
                gold = SpiderOrange400,
                dim = 0.85f,
                rotSpeed = 0.8f,
                breatheAmp = 0.022f
            )
        }
    }

    val pointCount = remember(settings.hudParticleDensity) {
        (160 + (settings.hudParticleDensity.toInt().coerceIn(1, 10) * 38))
    }

    val points = remember(pointCount) {
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        List(pointCount) { i ->
            val y = 1.0 - (i.toDouble() / (pointCount - 1).coerceAtLeast(1)) * 2.0
            val r = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val theta = goldenAngle * i
            val slot = when {
                i % 23 == 5 || i % 23 == 17 -> 2
                i % 3 == 0 -> 1
                else -> 0
            }
            val size = 1.5f + ((i * 7919) % 100) / 100f * 1.9f
            OrbPoint(
                x = (cos(theta) * r).toFloat(),
                y = y.toFloat(),
                z = (sin(theta) * r).toFloat(),
                colorSlot = slot,
                baseSize = size,
                phase = ((i * 131) % 360) * (PI.toFloat() / 180f)
            )
        }
    }

    val ringColor = remember(settings.hudRingHex) {
        parseHexColor(settings.hudRingHex, Color(0xFFC8D2D7))
    }
    val glowColor = remember(settings.hudGlowHex) {
        parseHexColor(settings.hudGlowHex, SpiderTeal400)
    }
    val glow2Color = remember(settings.hudGlow2Hex) {
        parseHexColor(settings.hudGlow2Hex, Color(0xFF8B5CF6))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val minDim = min(size.width, size.height)
        if (minDim < 10f) return@Canvas

        val sizeScale = (settings.hudSizeDp.toFloat() / 52f).coerceIn(0.46f, 1.85f)
        val baseRadius = minDim * 0.34f * sizeScale
        val masterOpacity = settings.hudOpacity.toFloat().coerceIn(0.2f, 1.0f)
        val glowStrength = settings.hudGlowIntensity.toFloat().coerceIn(0.1f, 1.0f)
        val particleBrightness = settings.hudParticleBrightness.toFloat().coerceIn(0.2f, 1.0f)
        val speedFactor = (if (animationLevel == "LOW") 0.45f else 1f) *
            settings.hudSpeed.toFloat().coerceIn(0.2f, 2.5f)
        val elapsed = (frameTimeNs / 1_000_000_000.0).toFloat()

        val breathe = 1f + sin(elapsed * 1.9f * speedFactor) * palette.breatheAmp +
            (audioLevel.coerceIn(0f, 1f) * 0.085f)
        val radius = baseRadius * breathe

        // Soft ambient radial core glow behind the sphere
        val haloRadius = radius * 1.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.main.copy(alpha = (0.20f + audioLevel * 0.14f) * glowStrength * masterOpacity),
                    glowColor.copy(alpha = 0.09f * glowStrength * masterOpacity),
                    glow2Color.copy(alpha = 0.04f * glowStrength * masterOpacity),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy)
        )

        // Optional status ring
        if (settings.hudShowStatusRing) {
            drawCircle(
                color = palette.main.copy(alpha = (0.22f + 0.12f * sin(elapsed * 2.2f)) * masterOpacity),
                radius = radius * 1.13f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f)
            )
        }

        // Optional outer border ring
        if (settings.hudShowBorder) {
            drawCircle(
                color = ringColor.copy(alpha = 0.24f * masterOpacity),
                radius = radius * 1.24f,
                center = Offset(cx, cy),
                style = Stroke(width = (settings.hudRingThickness.toFloat() * 1.2f).coerceIn(1f, 5f))
            )
        }

        val rotY = elapsed * palette.rotSpeed * 0.55f * speedFactor
        val rotX = -0.35f + sin(elapsed * 0.45f * speedFactor) * 0.14f
        val cosY = cos(rotY)
        val sinY = sin(rotY)
        val cosX = cos(rotX)
        val sinX = sin(rotX)

        // Optional tilted orbital rings
        if (settings.hudShowOrbitalRings) {
            val count = settings.hudRingCount.toInt().coerceIn(1, 3)
            val thickness = settings.hudRingThickness.toFloat().coerceIn(0.6f, 4.0f)
            repeat(count) { rIdx ->
                val tilt = if (rIdx == 0) 0.52f else if (rIdx == 1) -0.78f else 0.18f
                val rMult = 1.26f + rIdx * 0.18f
                val yaw = rIdx * 1.1f + elapsed * (if (rIdx % 2 == 0) 0.48f else -0.36f) * speedFactor
                val cosT = cos(tilt)
                val sinT = sin(tilt)
                val cosYaw = cos(yaw)
                val sinYaw = sin(yaw)
                val ringPath = Path()
                val steps = 64
                for (s in 0..steps) {
                    val a = (s.toFloat() / steps) * (2f * PI.toFloat())
                    val rx = cos(a) * rMult
                    val rz = sin(a) * rMult
                    val ry1 = -rz * sinT
                    val rz1 = rz * cosT
                    val rx2 = rx * cosYaw - rz1 * sinYaw
                    val rz2 = rx * sinYaw + rz1 * cosYaw
                    val px1 = rx2 * cosY - rz2 * sinY
                    val pz1 = rx2 * sinY + rz2 * cosY
                    val py2 = ry1 * cosX - pz1 * sinX
                    val pz2 = ry1 * sinX + pz1 * cosX
                    val persp = 1f / (1.35f - pz2 * 0.35f)
                    val sx = cx + px1 * radius * persp
                    val sy = cy + py2 * radius * persp
                    if (s == 0) ringPath.moveTo(sx, sy) else ringPath.lineTo(sx, sy)
                }
                ringPath.close()
                drawPath(
                    path = ringPath,
                    color = palette.accent.copy(alpha = 0.24f * masterOpacity),
                    style = Stroke(width = thickness)
                )

                // Travelling bright node on ring
                val nodeAngle = elapsed * (if (rIdx % 2 == 0) 1.2f else -0.9f) * speedFactor + rIdx * 2f
                val nx = cos(nodeAngle) * rMult
                val nz = sin(nodeAngle) * rMult
                val ny1 = -nz * sinT
                val nz1 = nz * cosT
                val nx2 = nx * cosYaw - nz1 * sinYaw
                val nz2 = nx * sinYaw + nz1 * cosYaw
                val npx1 = nx2 * cosY - nz2 * sinY
                val npz1 = nx2 * sinY + nz2 * cosY
                val npy2 = ny1 * cosX - npz1 * sinX
                val npz2 = ny1 * sinX + npz1 * cosX
                val npersp = 1f / (1.35f - npz2 * 0.35f)
                val sx = cx + npx1 * radius * npersp
                val sy = cy + npy2 * radius * npersp
                drawCircle(
                    color = palette.gold.copy(alpha = 0.85f * masterOpacity),
                    radius = 5.5f * npersp,
                    center = Offset(sx, sy)
                )
            }
        }

        // Render back hemisphere first, then front hemisphere for 3D depth
        for (pass in 0..1) {
            val drawFront = pass == 1
            for (p in points) {
                val x1 = p.x * cosY - p.z * sinY
                val z1 = p.x * sinY + p.z * cosY
                val y2 = p.y * cosX - z1 * sinX
                val z2 = p.y * sinX + z1 * cosX
                val isFront = z2 > -0.10f
                if (isFront != drawFront) continue

                val persp = 1f / (1.35f - z2 * 0.35f)
                val sx = cx + x1 * radius * persp
                val sy = cy + y2 * radius * persp
                val twinkle = 0.72f + 0.28f * sin(elapsed * 2.4f * speedFactor + p.phase)
                val baseColor = when (p.colorSlot) {
                    2 -> palette.gold
                    1 -> palette.accent
                    else -> palette.main
                }
                val alpha = ((if (isFront) 0.72f else 0.24f) * palette.dim * twinkle * particleBrightness * masterOpacity)
                    .coerceIn(0f, 1f)
                val dotRadius = p.baseSize * (if (isFront) 1.55f else 1.0f) * persp *
                    (1f + audioLevel * 0.35f)

                // Soft glow halo on front dots
                if (isFront && glowStrength > 0.25f) {
                    drawCircle(
                        color = baseColor.copy(alpha = alpha * 0.24f * glowStrength),
                        radius = dotRadius * 3.1f,
                        center = Offset(sx, sy)
                    )
                }
                drawCircle(
                    color = baseColor.copy(alpha = alpha),
                    radius = dotRadius,
                    center = Offset(sx, sy)
                )
            }
        }
    }
}
