package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SpiderLogoBadge
import com.example.ui.theme.RajdhaniFontFamily
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderCyan200
import com.example.ui.theme.SpiderCyan300
import com.example.ui.theme.SpiderCyan400
import com.example.ui.theme.SpiderEmerald500
import com.example.ui.theme.SpiderGold
import com.example.ui.theme.SpiderStageDark
import com.example.ui.theme.SpiderTeal200
import com.example.ui.theme.SpiderTeal300
import com.example.ui.theme.SpiderTeal400
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private val BOOT_PHASES = listOf(
    "Initializing Spider Core",
    "Linking neural lattice",
    "Calibrating voice engine",
    "Spider AI ready"
)

private const val INTRO_DURATION_MS = 4200L

@Composable
fun IntroScreen(
    reducedMotion: Boolean = false,
    onFinish: () -> Unit
) {
    var progress by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(false) }
    var frameNs by remember { mutableLongStateOf(0L) }
    val exitScale = remember { Animatable(1f) }
    val exitAlpha = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    fun triggerExit() {
        if (leaving) return
        leaving = true
        scope.launch {
            launch { exitScale.animateTo(1.06f, tween(420, easing = EaseOut)) }
            exitAlpha.animateTo(0f, tween(440, easing = EaseOut))
            onFinish()
        }
    }

    LaunchedEffect(Unit) {
        val startMs = System.currentTimeMillis()
        while (!leaving) {
            val elapsed = System.currentTimeMillis() - startMs
            progress = ((elapsed.toFloat() / INTRO_DURATION_MS) * 100f).toInt().coerceIn(0, 100)
            if (elapsed >= INTRO_DURATION_MS) {
                triggerExit()
                break
            }
            delay(28L)
        }
    }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            frameNs = withFrameNanos { it } - start
        }
    }

    val globePts = remember {
        val n = 220
        val golden = PI * (3.0 - sqrt(5.0))
        List(n) { i ->
            val y = 1.0 - (i.toDouble() / (n - 1)) * 2.0
            val r = sqrt((1.0 - y * y).coerceAtLeast(0.0))
            val th = golden * i
            Triple(
                floatArrayOf((cos(th) * r).toFloat(), y.toFloat(), (sin(th) * r).toFloat()),
                i % 29 == 0,
                1.2f + ((i * 7919) % 100) / 100f * 1.5f
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "intro")
    val orbitDeg by infinite.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "orbit"
    )
    val tiltY by infinite.animateFloat(
        -10f, 10f,
        infiniteRepeatable(tween(2600, easing = EaseInOut), RepeatMode.Reverse),
        label = "tiltY"
    )
    val glowPulse by infinite.animateFloat(
        0.55f, 1.0f,
        infiniteRepeatable(tween(1300, easing = EaseInOut), RepeatMode.Reverse),
        label = "glowPulse"
    )

    val phaseLabel = BOOT_PHASES[(progress / 26).coerceIn(0, BOOT_PHASES.lastIndex)]
    val elapsedSec = (frameNs / 1_000_000_000.0).toFloat()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = exitScale.value
                scaleY = exitScale.value
                alpha = exitAlpha.value
            }
            .background(SpiderStageDark)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::triggerExit
            )
            .testTag("intro_screen")
    ) {
        // Layer 1 & 2 — Stage ambient glows + 3D Fibonacci globe & orbital rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.38f
            val radius = min(w, h) * 0.25f

            drawCircle(
                Brush.radialGradient(
                    listOf(SpiderCyan400.copy(alpha = 0.11f), Color.Transparent),
                    Offset(cx, h * 0.20f),
                    w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(cx, h * 0.20f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(SpiderTeal400.copy(alpha = 0.09f), Color.Transparent),
                    Offset(w * 0.12f, h * 0.85f),
                    w * 0.58f
                ),
                radius = w * 0.58f,
                center = Offset(w * 0.12f, h * 0.85f)
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(SpiderEmerald500.copy(alpha = 0.08f), Color.Transparent),
                    Offset(w * 0.92f, h * 0.38f),
                    w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.92f, h * 0.38f)
            )

            // Pulsing core halo
            val haloR = radius * 1.32f + sin(elapsedSec * 2.4f) * 8f
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        SpiderTeal400.copy(alpha = 0.18f),
                        SpiderCyan300.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    Offset(cx, cy),
                    haloR
                ),
                radius = haloR,
                center = Offset(cx, cy)
            )

            if (!reducedMotion) {
                val rotY = elapsedSec * 0.55f
                val rotX = -0.36f + sin(elapsedSec * 0.4f) * 0.08f
                val cosY = cos(rotY)
                val sinY = sin(rotY)
                val cosX = cos(rotX)
                val sinX = sin(rotX)

                for ((xyz, isGold, sz) in globePts) {
                    val x1 = xyz[0] * cosY - xyz[2] * sinY
                    val z1 = xyz[0] * sinY + xyz[2] * cosY
                    val y2 = xyz[1] * cosX - z1 * sinX
                    val z2 = xyz[1] * sinX + z1 * cosX
                    val persp = 1f / (1.55f - z2 * 0.55f)
                    val sx = cx + x1 * radius * persp
                    val sy = cy + y2 * radius * persp
                    val front = z2 > -0.15f
                    val alpha = (if (front) 0.85f else 0.28f) * (elapsedSec * 1.4f).coerceIn(0f, 1f)
                    val c = when {
                        isGold -> SpiderGold
                        front -> SpiderCyan300
                        else -> SpiderTeal400
                    }
                    drawCircle(c.copy(alpha = alpha), radius = sz * (if (front) 1.5f else 1.0f), center = Offset(sx, sy))
                }

                // Two counter-tilted orbital hairline rings + travelling nodes
                val ringConfigs = listOf(
                    Triple(0.52f, 1.42f, 0.55f),
                    Triple(-0.78f, 1.66f, -0.38f)
                )
                ringConfigs.forEachIndexed { idx, (tilt, rMult, speed) ->
                    val cosT = cos(tilt)
                    val sinT = sin(tilt)
                    val yaw = idx * 1.1f + elapsedSec * speed * 0.25f
                    val cosYaw = cos(yaw)
                    val sinYaw = sin(yaw)
                    val path = Path()
                    val segs = 64
                    for (s in 0..segs) {
                        val a = (s.toFloat() / segs) * (2f * PI.toFloat())
                        val x = cos(a) * rMult
                        val z = sin(a) * rMult
                        val y1 = -z * sinT
                        val z1 = z * cosT
                        val x2 = x * cosYaw - z1 * sinYaw
                        val z2 = x * sinYaw + z1 * cosYaw
                        val rx1 = x2 * cosY - z2 * sinY
                        val rz1 = x2 * sinY + z2 * cosY
                        val ry2 = y1 * cosX - rz1 * sinX
                        val rz2 = y1 * sinX + rz1 * cosX
                        val persp = 1f / (1.55f - rz2 * 0.55f)
                        val px = cx + rx1 * radius * persp
                        val py = cy + ry2 * radius * persp
                        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
                    }
                    path.close()
                    drawPath(path, SpiderCyan300.copy(alpha = 0.22f), style = Stroke(1.2f))

                    // Travelling nodes
                    val count = if (idx == 0) 10 else 8
                    for (n in 0 until count) {
                        val a = (n.toFloat() / count) * (2f * PI.toFloat()) + elapsedSec * speed
                        val x = cos(a) * rMult
                        val z = sin(a) * rMult
                        val y1 = -z * sinT
                        val z1 = z * cosT
                        val x2 = x * cosYaw - z1 * sinYaw
                        val z2 = x * sinYaw + z1 * cosYaw
                        val rx1 = x2 * cosY - z2 * sinY
                        val rz1 = x2 * sinY + z2 * cosY
                        val ry2 = y1 * cosX - rz1 * sinX
                        val rz2 = y1 * sinX + rz1 * cosX
                        val persp = 1f / (1.55f - rz2 * 0.55f)
                        val px = cx + rx1 * radius * persp
                        val py = cy + ry2 * radius * persp
                        drawCircle(
                            color = (if (n % 3 == 0) SpiderGold else SpiderCyan300).copy(alpha = 0.8f * persp),
                            radius = 3.2f * persp,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            // Soft vignette overlay
            drawRect(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.72f
                )
            )
        }

        // Layer 3 & 4 — Emblem + Staggered Title
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.28f))

            Box(contentAlignment = Alignment.Center) {
                // Pulsing halo ring
                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .scale(0.94f + glowPulse * 0.12f)
                        .clip(RoundedCornerShape(42.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SpiderCyan400.copy(alpha = 0.28f * glowPulse),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Rotating orbital hairline square
                if (!reducedMotion) {
                    Box(
                        modifier = Modifier
                            .size(172.dp)
                            .rotate(orbitDeg)
                            .border(1.dp, SpiderCyan300.copy(alpha = 0.25f), RoundedCornerShape(44.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-3).dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(SpiderCyan300)
                        )
                    }
                }
                // Living 3D tilted real logo
                SpiderLogoBadge(
                    size = 128.dp,
                    cornerRadius = 30.dp,
                    borderColor = SpiderCyan300.copy(alpha = 0.40f),
                    glowColor = SpiderCyan400.copy(alpha = 0.45f),
                    modifier = Modifier.graphicsLayer {
                        if (!reducedMotion) {
                            rotationY = tiltY
                            cameraDistance = 12f * density
                        }
                    }
                )
            }

            Spacer(Modifier.height(34.dp))

            val letters = "SPIDER AI".toList()
            val revealFraction = (progress / 55f).coerceIn(0f, 1f)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                letters.forEachIndexed { idx, ch ->
                    val charAlpha = if (reducedMotion) 1f else {
                        ((revealFraction * 1.6f) - (idx * 0.08f)).coerceIn(0f, 1f)
                    }
                    val charOffset = if (reducedMotion) 0f else (1f - charAlpha) * 14f
                    Text(
                        text = if (ch == ' ') "  " else ch.toString(),
                        style = TextStyle(
                            fontFamily = RajdhaniFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            letterSpacing = 9.sp,
                            brush = Brush.horizontalGradient(
                                listOf(SpiderCyan200, Color.White, SpiderTeal200)
                            )
                        ),
                        modifier = Modifier
                            .alpha(charAlpha)
                            .offset(y = charOffset.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, SpiderCyan300.copy(alpha = 0.65f), Color.Transparent)
                        )
                    )
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "THINK • CREATE • EVOLVE",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 10.5.sp,
                letterSpacing = 3.8.sp,
                color = SpiderCyan200.copy(alpha = 0.72f)
            )

            Spacer(Modifier.weight(0.55f))

            // Layer 5 — Loading bar + phase label
            Column(
                modifier = Modifier.width(232.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((progress / 100f).coerceIn(0.02f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(SpiderTeal400, SpiderCyan300, SpiderTeal300)
                                )
                            )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = phaseLabel.uppercase(),
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.6.sp,
                        color = SpiderCyan200.copy(alpha = 0.65f)
                    )
                    Text(
                        text = "$progress%",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 8.5.sp,
                        color = SpiderTeal300.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Text(
                text = "TAP TO SKIP",
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.sp,
                letterSpacing = 2.8.sp,
                color = Color.White.copy(alpha = 0.30f)
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}
