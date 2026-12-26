package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.SpiderEmerald500

@Composable
fun SpiderLogoBadge(
    size: Dp,
    cornerRadius: Dp = (size.value * 0.25f).dp,
    borderColor: Color = SpiderEmerald500.copy(alpha = 0.35f),
    glowColor: Color = SpiderEmerald500.copy(alpha = 0.35f),
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(cornerRadius)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_spider_logo_1798263560253)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 16.dp, shape = shape, ambientColor = glowColor, spotColor = glowColor)
            .clip(shape)
            .background(Color(0xFF021011))
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = R.drawable.img_spider_logo_1798263560253,
            contentDescription = "Spider AI logo",
            placeholder = previewPainter,
            error = previewPainter,
            modifier = Modifier.size(size),
            contentScale = ContentScale.Crop
        )
    }
}
