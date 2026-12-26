package com.example.ui.components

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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAmber300
import com.example.ui.theme.SpiderCyan300
import com.example.ui.theme.SpiderCyan400
import com.example.ui.theme.SpiderEmerald300
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderRose300
import com.example.ui.theme.SpiderRose400
import com.example.ui.theme.SpiderTeal300
import com.example.ui.theme.SpiderTeal400
import com.example.ui.theme.SpiderViolet400
import com.example.ui.theme.SpiderViolet500

enum class ChipTone { TEAL, EMERALD, AMBER, ROSE, CYAN, VIOLET }

@Composable
fun MagicGlassBackdrop(modifier: Modifier = Modifier) {
    val tokens = LocalSpiderTokens.current
    val alphaMul = if (tokens.isDark) 1f else 0.45f
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = tokens.stageBg)
        // Teal ambient glow (top-center)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SpiderTeal400.copy(alpha = 0.095f * alphaMul), Color.Transparent),
                center = Offset(size.width * 0.5f, size.height * 0.14f),
                radius = size.minDimension * 0.85f
            ),
            radius = size.minDimension * 0.85f,
            center = Offset(size.width * 0.5f, size.height * 0.14f)
        )
        // Violet ambient glow (bottom-right)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SpiderViolet500.copy(alpha = 0.075f * alphaMul), Color.Transparent),
                center = Offset(size.width * 0.88f, size.height * 0.82f),
                radius = size.minDimension * 0.78f
            ),
            radius = size.minDimension * 0.78f,
            center = Offset(size.width * 0.88f, size.height * 0.82f)
        )
        // Cyan ambient glow (left)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SpiderCyan400.copy(alpha = 0.055f * alphaMul), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * 0.48f),
                radius = size.minDimension * 0.65f
            ),
            radius = size.minDimension * 0.65f,
            center = Offset(size.width * 0.08f, size.height * 0.48f)
        )
    }
}

@Composable
fun GlassHairline(modifier: Modifier = Modifier, tint: Color? = null) {
    val tokens = LocalSpiderTokens.current
    val centerColor = tint ?: tokens.glassHighlight
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, centerColor, Color.Transparent)
                )
            )
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderColor: Color? = null,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val tokens = LocalSpiderTokens.current
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(tokens.glassCardTop, tokens.glassCardBottom)
                )
            )
            .border(1.dp, borderColor ?: tokens.glassBorder, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun MgSection(title: String, modifier: Modifier = Modifier) {
    val tokens = LocalSpiderTokens.current
    Text(
        text = title.uppercase(),
        modifier = modifier.padding(start = 4.dp, bottom = 8.dp),
        fontFamily = ShareTechMonoFontFamily,
        fontSize = 10.sp,
        letterSpacing = 2.4.sp,
        color = tokens.tealText.copy(alpha = 0.85f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun MgChip(
    text: String,
    tone: ChipTone = ChipTone.TEAL,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpiderTokens.current
    val (bg, border, fg) = when (tone) {
        ChipTone.TEAL -> Triple(SpiderTeal400.copy(alpha = 0.14f), SpiderTeal400.copy(alpha = 0.35f), tokens.tealText)
        ChipTone.EMERALD -> Triple(SpiderEmerald400.copy(alpha = 0.14f), SpiderEmerald400.copy(alpha = 0.35f), tokens.emeraldText)
        ChipTone.AMBER -> Triple(SpiderAmber300.copy(alpha = 0.14f), SpiderAmber300.copy(alpha = 0.36f), tokens.amberText)
        ChipTone.ROSE -> Triple(SpiderRose400.copy(alpha = 0.15f), SpiderRose400.copy(alpha = 0.38f), tokens.roseText)
        ChipTone.CYAN -> Triple(SpiderCyan400.copy(alpha = 0.14f), SpiderCyan400.copy(alpha = 0.35f), tokens.cyanText)
        ChipTone.VIOLET -> Triple(SpiderViolet400.copy(alpha = 0.15f), SpiderViolet400.copy(alpha = 0.36f), tokens.violetText)
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 9.sp,
            letterSpacing = 1.8.sp,
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun MgRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null
) {
    val tokens = LocalSpiderTokens.current
    val effectiveTint = iconTint ?: tokens.tealText
    val rowMod = if (onClick != null) {
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
    } else {
        modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    }
    Row(
        modifier = rowMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(effectiveTint.copy(alpha = 0.14f))
                .border(1.dp, effectiveTint.copy(alpha = 0.28f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = effectiveTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = tokens.inkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.inkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = trailing
            )
        }
    }
}

@Composable
fun MgSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpiderTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(if (tokens.isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.05f))
            .border(1.dp, tokens.glassBorder, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) Brush.horizontalGradient(listOf(tokens.accentSoft, tokens.accentPartner.copy(alpha = 0.16f)))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .then(
                        if (selected) Modifier.border(1.dp, tokens.accentBorder, CircleShape)
                        else Modifier
                    )
                    .clickable { onSelect(index) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = if (selected) tokens.inkPrimary else tokens.inkSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MgNote(
    text: String,
    tone: ChipTone = ChipTone.TEAL,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpiderTokens.current
    val (bg, border, fg) = when (tone) {
        ChipTone.ROSE -> Triple(SpiderRose400.copy(alpha = 0.10f), SpiderRose400.copy(alpha = 0.28f), tokens.roseText)
        ChipTone.AMBER -> Triple(SpiderAmber300.copy(alpha = 0.10f), SpiderAmber300.copy(alpha = 0.28f), tokens.amberText)
        ChipTone.EMERALD -> Triple(SpiderEmerald400.copy(alpha = 0.10f), SpiderEmerald400.copy(alpha = 0.28f), tokens.emeraldText)
        ChipTone.CYAN -> Triple(SpiderCyan400.copy(alpha = 0.10f), SpiderCyan400.copy(alpha = 0.28f), tokens.cyanText)
        ChipTone.VIOLET -> Triple(SpiderViolet400.copy(alpha = 0.10f), SpiderViolet400.copy(alpha = 0.28f), tokens.violetText)
        ChipTone.TEAL -> Triple(SpiderTeal400.copy(alpha = 0.10f), SpiderTeal400.copy(alpha = 0.28f), tokens.tealText)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = fg,
            lineHeight = 17.sp
        )
    }
}

@Composable
fun WaveBars(
    color: Color = SpiderTeal300,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveBars")
    val baseHeights = listOf(0.40f, 0.75f, 1.0f, 0.65f, 0.45f)
    val delays = listOf(0, 150, 300, 450, 600)
    Row(
        modifier = modifier.height(16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.5.dp)
    ) {
        baseHeights.forEachIndexed { idx, h ->
            val phase by transition.animateFloat(
                initialValue = 0.45f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550, delayMillis = delays[idx], easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bar_$idx"
            )
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16f * h * phase).dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.65f + 0.35f * phase))
            )
        }
    }
}

@Composable
fun ThinkingDots(
    color: Color = SpiderTeal300,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "thinkingDots")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val offsetY by transition.animateFloat(
                initialValue = 0f,
                targetValue = -4.5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, delayMillis = idx * 160),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot_$idx"
            )
            Box(
                modifier = Modifier
                    .offset(y = offsetY.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun AccentGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val tokens = LocalSpiderTokens.current
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(tokens.accent, tokens.accentPartner))
    } else {
        Brush.horizontalGradient(
            listOf(tokens.accent.copy(alpha = 0.35f), tokens.accentPartner.copy(alpha = 0.35f))
        )
    }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(brush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = Color(0xFF02080B),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Color(0xFF02080B).copy(alpha = if (enabled) 1f else 0.55f),
            maxLines = 1
        )
    }
}
