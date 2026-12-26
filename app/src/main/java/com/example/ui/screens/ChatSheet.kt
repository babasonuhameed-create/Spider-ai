package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.MessageProvenance
import com.example.data.MessageRole
import com.example.ui.components.ChipTone
import com.example.ui.components.GlassHairline
import com.example.ui.components.MagicGlassBackdrop
import com.example.ui.components.MgChip
import com.example.ui.components.SpiderLogoBadge
import com.example.ui.components.ThinkingDots
import com.example.ui.theme.LocalSpiderTokens
import com.example.ui.theme.ShareTechMonoFontFamily
import com.example.ui.theme.SpiderAmber300
import com.example.ui.theme.SpiderAmber400
import com.example.ui.theme.SpiderCodeBlockBg
import com.example.ui.theme.SpiderCyan400
import com.example.ui.theme.SpiderCyan700
import com.example.ui.theme.SpiderEmerald400
import com.example.ui.theme.SpiderEmerald500
import com.example.ui.theme.SpiderEmerald600
import com.example.ui.theme.SpiderRose100
import com.example.ui.theme.SpiderRose300
import com.example.ui.theme.SpiderRose400
import com.example.ui.theme.SpiderRose500
import com.example.ui.theme.SpiderRose950
import com.example.ui.theme.SpiderTeal300
import com.example.ui.theme.SpiderTeal700
import com.example.ui.theme.SpiderTeal800
import com.example.ui.theme.SpiderViolet400

private sealed interface ContentSegment {
    data class TextBlock(val text: String) : ContentSegment
    data class CodeBlock(val language: String, val code: String) : ContentSegment
}

private fun parseMessageSegments(raw: String): List<ContentSegment> {
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n([\\s\\S]*?)```")
    val segments = mutableListOf<ContentSegment>()
    var cursor = 0
    for (m in regex.findAll(raw)) {
        if (m.range.first > cursor) {
            val before = raw.substring(cursor, m.range.first).trim()
            if (before.isNotEmpty()) segments.add(ContentSegment.TextBlock(before))
        }
        val lang = m.groupValues[1].ifBlank { "code" }
        val code = m.groupValues[2].trimEnd()
        segments.add(ContentSegment.CodeBlock(lang, code))
        cursor = m.range.last + 1
    }
    if (cursor < raw.length) {
        val after = raw.substring(cursor).trim()
        if (after.isNotEmpty()) segments.add(ContentSegment.TextBlock(after))
    }
    if (segments.isEmpty() && raw.isNotBlank()) {
        segments.add(ContentSegment.TextBlock(raw))
    }
    return segments
}

@Composable
fun ChatSheet(
    assistantName: String,
    messages: List<ChatMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    speakingMessageId: String?,
    lastErrorPrompt: String?,
    onSend: (String) -> Unit,
    onStopGenerating: () -> Unit,
    onListenToggle: (ChatMessage) -> Unit,
    onCodeAction: (action: String, code: String) -> Unit,
    onToggleHidden: (ChatMessage) -> Unit,
    onDelete: (ChatMessage) -> Unit,
    onCopiedToast: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    val tokens = LocalSpiderTokens.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    var input by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    var previewCode by remember { mutableStateOf<Pair<String, String>?>(null) }

    val hiddenCount = remember(messages) { messages.count { it.hiddenFlag } }
    val visibleMessages = remember(messages, showHidden) {
        if (showHidden) messages else messages.filter { !it.hiddenFlag }
    }

    LaunchedEffect(visibleMessages.size, streamingReply) {
        val target = visibleMessages.size + (if (streamingReply != null) 1 else 0)
        if (target > 0) {
            runCatching { listState.animateScrollToItem(target - 1) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onClose)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .fillMaxHeight(0.94f)
                .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                .background(tokens.panelBg)
                .border(
                    1.dp,
                    tokens.glassBorder,
                    RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
                )
                .clickable(enabled = false, onClick = {})
                .imePadding()
                .testTag("chat_sheet")
        ) {
            MagicGlassBackdrop()

            Column(modifier = Modifier.fillMaxSize()) {
                GlassHairline(tint = tokens.glassHighlight)

                // Mobile drag handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp, bottom = 6.dp)
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(tokens.inkTertiary.copy(alpha = 0.45f))
                )

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        SpiderTeal300.copy(alpha = 0.25f),
                                        SpiderEmerald500.copy(alpha = 0.25f)
                                    )
                                )
                            )
                            .border(1.dp, tokens.accentBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = tokens.tealText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$assistantName Chat",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "CHAT • CODE • PREVIEW • GENERATE",
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.5.sp,
                            letterSpacing = 2.0.sp,
                            color = tokens.tealText.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }

                    if (hiddenCount > 0) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .clickable { showHidden = !showHidden },
                            contentAlignment = Alignment.Center
                        ) {
                            MgChip(
                                text = if (showHidden) "Showing $hiddenCount" else "Hidden $hiddenCount",
                                tone = if (showHidden) ChipTone.AMBER else ChipTone.TEAL
                            )
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.06f else 0.55f))
                            .border(1.dp, tokens.glassBorder, CircleShape)
                            .testTag("chat_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close chat",
                            tint = tokens.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                GlassHairline(tint = tokens.hairline)

                // Conversation thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (visibleMessages.isEmpty() && streamingReply == null) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 56.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SpiderLogoBadge(size = 56.dp, cornerRadius = 16.dp)
                                Text(
                                    text = "Start talking to $assistantName",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tokens.inkPrimary
                                )
                                Text(
                                    text = "Ask questions, write or debug code, or tap Listen on any reply for Gemini / ElevenLabs speech.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.inkSecondary
                                )
                            }
                        }
                    }

                    items(visibleMessages, key = { it.id.ifBlank { "${it.role}_${it.hashCode()}" } }) { msg ->
                        if (MessageRole.fromRaw(msg.role) == MessageRole.USER) {
                            UserBubble(msg)
                        } else {
                            AssistantBubble(
                                msg = msg,
                                isSpeaking = speakingMessageId == msg.id,
                                onListen = { onListenToggle(msg) },
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onCopiedToast("Copied to clipboard")
                                },
                                onToggleHidden = { onToggleHidden(msg) },
                                onDelete = { onDelete(msg) },
                                onRetry = if (msg.errorCode != null && !lastErrorPrompt.isNullOrBlank()) {
                                    { onSend(lastErrorPrompt) }
                                } else null,
                                onCopyCode = { code ->
                                    clipboard.setText(AnnotatedString(code))
                                    onCopiedToast("Code copied")
                                },
                                onPreviewCode = { lang, code -> previewCode = lang to code },
                                onDownloadCode = { lang, code ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "spider_snippet.$lang")
                                        putExtra(Intent.EXTRA_TEXT, code)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Export code"))
                                },
                                onCodeAction = onCodeAction
                            )
                        }
                    }

                    if (streamingReply != null) {
                        item(key = "streaming_bubble") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.92f)
                                    .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
                                    .background(Color.White.copy(alpha = if (tokens.isDark) 0.055f else 0.72f))
                                    .border(1.dp, tokens.accentBorder.copy(alpha = 0.45f), RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    ThinkingDots(color = tokens.tealText)
                                    Text(
                                        text = "$assistantName soch raha hai…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.tealText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onStopGenerating)
                                            .testTag("chat_stop_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MgChip(text = "STOP", tone = ChipTone.ROSE)
                                    }
                                }
                                if (streamingReply.isNotBlank()) {
                                    Text(
                                        text = streamingReply,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.inkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom-pinned Composer
                GlassHairline(tint = tokens.hairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.panelBg.copy(alpha = 0.96f))
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp, max = 128.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = if (tokens.isDark) 0.06f else 0.72f))
                            .border(
                                1.dp,
                                if (input.isNotBlank()) SpiderTeal300.copy(alpha = 0.65f) else tokens.glassBorder,
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (input.isEmpty()) {
                            Text(
                                text = "Message $assistantName — baat, code ya kaam…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.inkTertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.inkPrimary),
                            cursorBrush = SolidColor(tokens.accent),
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chat_composer_input")
                        )
                    }

                    IconButton(
                        onClick = {
                            if (input.isNotBlank() && !isGenerating) {
                                onSend(input)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank() && !isGenerating,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (input.isNotBlank() && !isGenerating) {
                                    Brush.linearGradient(listOf(SpiderEmerald400, SpiderTeal300))
                                } else {
                                    Brush.linearGradient(
                                        listOf(SpiderEmerald500.copy(alpha = 0.35f), SpiderTeal300.copy(alpha = 0.35f))
                                    )
                                }
                            )
                            .testTag("chat_send_button")
                    ) {
                        if (isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color(0xFF02080B),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send message",
                                tint = Color(0xFF02080B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (previewCode != null) {
        val (lang, code) = previewCode!!
        AlertDialog(
            onDismissRequest = { previewCode = null },
            containerColor = SpiderCodeBlockBg,
            title = {
                Text(
                    text = "CODE PREVIEW • ${lang.uppercase()}",
                    fontFamily = ShareTechMonoFontFamily,
                    fontSize = 11.sp,
                    letterSpacing = 2.sp,
                    color = SpiderTeal300
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = code,
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 11.5.sp,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewCode = null }) {
                    Text("Close", color = SpiderTeal300)
                }
            }
        )
    }
}

@Composable
private fun UserBubble(msg: ChatMessage) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Column(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                .background(
                    if (msg.codeMode) {
                        Brush.linearGradient(listOf(SpiderCyan700.copy(alpha = 0.82f), SpiderTeal800.copy(alpha = 0.85f)))
                    } else {
                        Brush.linearGradient(listOf(SpiderEmerald600.copy(alpha = 0.90f), SpiderTeal700.copy(alpha = 0.90f)))
                    }
                )
                .then(
                    if (msg.codeMode) Modifier.border(1.dp, SpiderCyan400.copy(alpha = 0.30f), RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                    else Modifier
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (msg.codeMode) {
                MgChip(text = "CODE REQUEST", tone = ChipTone.CYAN)
            }
            Text(
                text = msg.content,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
        }
    }
}

@Composable
private fun AssistantBubble(
    msg: ChatMessage,
    isSpeaking: Boolean,
    onListen: () -> Unit,
    onCopy: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit,
    onRetry: (() -> Unit)?,
    onCopyCode: (String) -> Unit,
    onPreviewCode: (String, String) -> Unit,
    onDownloadCode: (String, String) -> Unit,
    onCodeAction: (String, String) -> Unit
) {
    val tokens = LocalSpiderTokens.current
    val isError = !msg.errorCode.isNullOrBlank()
    val prov = MessageProvenance.fromRaw(msg.provenance)
    val segments = remember(msg.content) { parseMessageSegments(msg.content) }

    Column(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
            .background(
                when {
                    isError -> SpiderRose950.copy(alpha = 0.72f)
                    msg.draftMode -> SpiderAmber400.copy(alpha = 0.12f)
                    else -> Color.White.copy(alpha = if (tokens.isDark) 0.055f else 0.78f)
                }
            )
            .border(
                1.dp,
                when {
                    isError -> SpiderRose500.copy(alpha = 0.40f)
                    msg.draftMode -> SpiderAmber400.copy(alpha = 0.35f)
                    else -> tokens.glassBorder
                },
                RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isError) {
                MgChip(text = msg.errorCode ?: "ERROR", tone = ChipTone.ROSE)
            } else {
                MgChip(
                    text = prov.chipLabel,
                    tone = when (prov) {
                        MessageProvenance.ELEVENLABS -> ChipTone.EMERALD
                        MessageProvenance.GROK, MessageProvenance.CODE -> ChipTone.CYAN
                        MessageProvenance.LOCAL -> ChipTone.EMERALD
                        MessageProvenance.GEMINI -> ChipTone.TEAL
                    }
                )
            }
            if (msg.hiddenFlag) {
                MgChip(text = "HIDDEN", tone = ChipTone.AMBER)
            }
        }

        segments.forEach { seg ->
            when (seg) {
                is ContentSegment.TextBlock -> {
                    Text(
                        text = seg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isError) SpiderRose100 else tokens.inkPrimary
                    )
                }
                is ContentSegment.CodeBlock -> {
                    CodeBlockCard(
                        language = seg.language,
                        code = seg.code,
                        onCopy = { onCopyCode(seg.code) },
                        onPreview = { onPreviewCode(seg.language, seg.code) },
                        onDownload = { onDownloadCode(seg.language, seg.code) },
                        onAction = { act -> onCodeAction(act, seg.code) }
                    )
                }
            }
        }

        // Actions row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (isError && onRetry != null) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .background(SpiderRose500.copy(alpha = 0.25f))
                        .border(1.dp, SpiderRose400.copy(alpha = 0.45f), CircleShape)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "RETRY",
                        fontFamily = ShareTechMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = SpiderRose100
                    )
                }
            } else {
                IconButton(onClick = onListen, modifier = Modifier.testTag("chat_listen_button")) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isSpeaking) "Stop speaking" else "Listen to reply",
                        tint = if (isSpeaking) SpiderTeal300 else tokens.inkSecondary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Copy message",
                        tint = tokens.inkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onToggleHidden) {
                Icon(
                    imageVector = if (msg.hiddenFlag) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = if (msg.hiddenFlag) "Restore message" else "Hide message",
                    tint = tokens.inkTertiary,
                    modifier = Modifier.size(17.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete message",
                    tint = SpiderRose300.copy(alpha = 0.72f),
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun CodeBlockCard(
    language: String,
    code: String,
    onCopy: () -> Unit,
    onPreview: () -> Unit,
    onDownload: () -> Unit,
    onAction: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SpiderCodeBlockBg)
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.045f))
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Code, null, tint = SpiderTeal300, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = language.uppercase(),
                fontFamily = ShareTechMonoFontFamily,
                fontSize = 9.5.sp,
                letterSpacing = 1.6.sp,
                color = SpiderTeal300,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onPreview) {
                Icon(Icons.Rounded.Visibility, "Preview code", tint = SpiderEmerald400, modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onDownload) {
                Icon(Icons.Rounded.Download, "Download/Share code", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(16.dp))
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, "Copy code", tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(15.dp))
            }
        }
        Text(
            text = code,
            fontFamily = ShareTechMonoFontFamily,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = Color.White.copy(alpha = 0.88f),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(12.dp)
        )
        // Explain / Fix / Improve action pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Explain" to SpiderViolet400,
                "Fix" to SpiderAmber300,
                "Improve" to SpiderEmerald400
            ).forEach { (label, color) ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .clickable { onAction(label) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.14f))
                            .border(1.dp, color.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = label.uppercase(),
                            fontFamily = ShareTechMonoFontFamily,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.4.sp,
                            color = color
                        )
                    }
                }
            }
        }
    }
}
