package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SpiderToast
import com.example.data.ToastKind
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAmber100
import com.example.ui.theme.SpiderAmberNoticeBg
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.SpiderEmerald300
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderErrorSurfaceDark
import com.example.ui.theme.SpiderRose100
import com.example.ui.theme.SpiderRose300
import com.example.ui.theme.SpiderRose400
import com.example.ui.theme.SpiderRose500
import com.example.ui.theme.SpiderTeal200
import com.example.ui.theme.SpiderTeal400
import com.example.ui.theme.SpiderToastTealBg

@Composable
fun SpiderToastBanner(
    toast: SpiderToast?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (toast != null) {
            val (bg, border, textColor, icon) = when (toast.kind) {
                ToastKind.OK -> Quad(
                    SpiderToastTealBg.copy(alpha = 0.96f),
                    SpiderEmerald400.copy(alpha = 0.35f),
                    SpiderEmerald300,
                    Icons.Rounded.Info
                )
                ToastKind.AMBER -> Quad(
                    SpiderAmberNoticeBg.copy(alpha = 0.96f),
                    SpiderAmber400.copy(alpha = 0.35f),
                    SpiderAmber100,
                    Icons.Rounded.WarningAmber
                )
                ToastKind.ERROR -> Quad(
                    SpiderErrorSurfaceDark.copy(alpha = 0.96f),
                    SpiderRose500.copy(alpha = 0.40f),
                    SpiderRose100,
                    Icons.Rounded.ErrorOutline
                )
                ToastKind.SYSTEM -> Quad(
                    SpiderToastTealBg.copy(alpha = 0.96f),
                    SpiderTeal400.copy(alpha = 0.32f),
                    SpiderTeal200,
                    Icons.Rounded.Info
                )
            }

            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(bg)
                    .border(1.dp, border, RoundedCornerShape(18.dp))
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    .testTag("toast_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (!toast.code.isNullOrBlank()) {
                        Text(
                            text = toast.code.uppercase(),
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.sp,
                            letterSpacing = 1.8.sp,
                            color = if (toast.kind == ToastKind.ERROR) SpiderRose300 else textColor.copy(alpha = 0.75f)
                        )
                    }
                    Text(
                        text = toast.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (toast.retryAction != null) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(SpiderRose500.copy(alpha = 0.25f))
                            .border(1.dp, SpiderRose400.copy(alpha = 0.45f), CircleShape)
                            .clickable {
                                onDismiss()
                                toast.retryAction.invoke()
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "RETRY",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = SpiderRose100
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        tint = textColor.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
