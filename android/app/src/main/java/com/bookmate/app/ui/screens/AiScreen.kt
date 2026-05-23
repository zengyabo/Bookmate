package com.bookmate.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.AiChatUi
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.theme.AppGradients

@Composable
fun AiScreen(
    messages: List<AiChatUi>,
    loading: Boolean,
    onSend: (String) -> Unit,
    onQuickAction: (String) -> Unit,
    onShowHistory: () -> Unit = {},
    onClearHistory: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = onShowHistory) {
                Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.primary)
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearHistory) {
                    Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Welcome — only when no messages
        if (messages.isEmpty()) {
            WelcomeHeader()
        }

        // Quick action chips — always visible when not loading and input empty
        if (input.isEmpty() && !loading) {
            QuickActionsRow(onQuickAction)
        }

        // Messages
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (messages.isEmpty()) {
                item { EmptyChatHint() }
            } else {
                itemsIndexed(messages, key = { i, _ -> i }) { _, item ->
                    ChatBubble(user = item.role == "user", text = item.text)
                }
            }

            if (loading) {
                item { TypingIndicator() }
            }
        }

        // Input bar
        InputBar(
            input = input,
            onInputChange = { input = it },
            onSend = {
                val msg = input.trim()
                if (msg.isNotEmpty()) {
                    onSend(msg)
                    input = ""
                }
            },
            loading = loading
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun WelcomeHeader() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        GradientText(
            text = "你好，想聊聊哪本书？",
            fontSize = MaterialTheme.typography.headlineMedium.fontSize,
            gradientColors = AppGradients.Primary,
            fontWeight = FontWeight.Bold,
            lineHeight = MaterialTheme.typography.headlineMedium.lineHeight
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "我是你的 AI 阅读伙伴，可以聊书、分析人物、推荐书单",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun QuickActionsRow(onQuickAction: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        QuickChip("推荐书籍", Icons.Outlined.AutoAwesome) {
            onQuickAction("请根据热门书单和我的阅读偏好，推荐 3 本适合我的书，每本说明推荐理由。")
        }
        QuickChip("分析角色", Icons.Outlined.PersonSearch) {
            onQuickAction("请梳理当前书中主要角色的性格、关系与核心冲突。")
        }
        QuickChip("总结章节", Icons.AutoMirrored.Outlined.ShortText) {
            onQuickAction("请帮我总结最近读的章节内容，提炼关键事件和伏笔。")
        }
    }
}

@Composable
private fun QuickChip(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        tonalElevation = 1.dp
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun EmptyChatHint() {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.AutoMirrored.Outlined.MenuBook,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(52.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "开始和 AI 聊聊你的阅读吧",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ChatBubble(user: Boolean, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start
    ) {
        if (!user) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        Surface(
            Modifier.widthIn(max = 300.dp),
            shape = if (user) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                    else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            color = if (user) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            tonalElevation = if (!user) 1.dp else 0.dp
        ) {
            if (user) {
                Text(
                    text,
                    Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    lineHeight = 22.sp,
                    fontSize = 15.sp
                )
            } else {
                MarkdownText(text, Modifier.padding(12.dp))
            }
        }

        if (user) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
            }
        }
    }
}

// ---- Markdown rendering ----

@Composable
private fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val codeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    val annotated = remember(text, codeBg) { parseMarkdown(text, codeBg) }
    Text(
        annotated,
        modifier,
        color = MaterialTheme.colorScheme.onSurface,
        lineHeight = 22.sp,
        fontSize = 15.sp
    )
}

private fun parseMarkdown(text: String, codeBackground: Color) = buildAnnotatedString {
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    val italicPattern = Regex("""\*(.+?)\*""")
    val codePattern = Regex("""`([^`]+)`""")

    var remaining = text
    while (remaining.isNotEmpty()) {
        val boldMatch = boldPattern.find(remaining)
        val italicMatch = italicPattern.find(remaining)
        val codeMatch = codePattern.find(remaining)

        val matches = listOfNotNull(
            boldMatch?.let { "bold" to it },
            italicMatch?.let { "italic" to it },
            codeMatch?.let { "code" to it }
        ).sortedBy { it.second.range.first }

        if (matches.isEmpty()) {
            append(remaining)
            break
        }

        val (type, match) = matches.first()

        if (match.range.first > 0) {
            append(remaining.substring(0, match.range.first))
        }

        val content = match.groupValues[1]
        when (type) {
            "bold" -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(content) }
            "italic" -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(content) }
            "code" -> withStyle(SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = codeBackground,
                fontSize = 14.sp
            )) { append(content) }
        }

        remaining = remaining.substring(match.range.last + 1)
    }
}

// ---- Typing indicator ----

@Composable
private fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")

    Row(
        Modifier.fillMaxWidth().padding(start = 38.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            tonalElevation = 1.dp
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                repeat(3) { i ->
                    val delay = i * 150
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 0.3f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(400, delayMillis = delay),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot$i"
                    )
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                    )
                    if (i < 2) Spacer(Modifier.width(5.dp))
                }
            }
        }
    }
}

// ---- Input bar ----

@Composable
private fun InputBar(
    input: String,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    loading: Boolean
) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 2.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = onInputChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        "输入你的阅读问题...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        fontSize = 14.sp
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(
                    if (input.isBlank() || loading) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.primary
                ),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onSend,
                    enabled = !loading && input.isNotBlank(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.Send,
                        null,
                        tint = if (input.isBlank() || loading) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                               else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
