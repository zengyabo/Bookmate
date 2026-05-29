package com.bookmate.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ──────────────────── Conversation List ────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationListScreen(
    userId: Long,
    onBack: () -> Unit,
    onChatClick: (Long, String) -> Unit,
    repository: BookmateRepository?
) {
    var conversations by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        conversations = repository?.getConversations(userId) ?: emptyList()
    }

    LaunchedEffect(userId) {
        loading = true
        load()
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Header
        Surface(shadowElevation = 1.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
                }
                Text("消息", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.weight(1f))
                if (conversations.isNotEmpty()) {
                    Text("${conversations.size}个对话", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    Spacer(Modifier.width(12.dp))
                }
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            }
        } else if (conversations.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(72.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("暂无消息", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text("去关注好友的主页发送私信吧", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            // Pull-to-refresh indicator
            if (refreshing) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(conversations) { conv ->
                    val partnerId = (conv["partnerId"] as? Number)?.toLong() ?: 0L
                    val partnerName = conv["partnerName"] as? String ?: "用户"
                    val lastMsg = conv["lastMessage"] as? String ?: ""
                    val lastTime = conv["lastTime"] as? String ?: ""
                    val unread = (conv["unread"] as? Number)?.toInt() ?: 0

                    val timeText = remember(lastTime) {
                        try {
                            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.getDefault())
                            val parsed = sdf.parse(lastTime.take(16))
                            if (parsed != null) {
                                val now = System.currentTimeMillis()
                                val diff = now - parsed.time
                                when {
                                    diff < 60_000 -> "刚刚"
                                    diff < 3_600_000 -> "${diff / 60_000}分钟前"
                                    diff < 86_400_000 -> "${diff / 3_600_000}小时前"
                                    else -> SimpleDateFormat("MM-dd", Locale.getDefault()).format(parsed)
                                }
                            } else lastTime.take(10)
                        } catch (_: Exception) { lastTime.take(10) }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChatClick(partnerId, partnerName) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar
                        Box(
                            Modifier.size(52.dp).clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(partnerName.take(1), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    partnerName,
                                    fontSize = 16.sp,
                                    fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(timeText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                            Spacer(Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    lastMsg,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (unread > 0) 0.8f else 0.55f),
                                    maxLines = 1
                                )
                                if (unread > 0) {
                                    Box(
                                        Modifier.size(if (unread > 99) 24.dp else 20.dp).clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            if (unread > 99) "99+" else "$unread",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(start = 80.dp, end = 16.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f)
                    )
                }
            }
        }
    }
}

// ──────────────────── Chat View ────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    userId: Long,
    partnerId: Long,
    partnerName: String,
    onBack: () -> Unit,
    repository: BookmateRepository?
) {
    var messages by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var inputText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(partnerId) {
        loading = true
        messages = repository?.getMessages(userId, partnerId) ?: emptyList()
        loading = false
        repository?.markMessagesRead(userId, partnerId)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Sent bubble gradient colors
    val sentBubbleColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    )

    LaunchedEffect(sendError) {
        sendError?.let {
            snackbarHostState.showSnackbar(it)
            sendError = null
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { scaffoldPadding ->
    Column(modifier = Modifier.fillMaxSize().padding(scaffoldPadding).background(MaterialTheme.colorScheme.background)) {
        // Header
        Surface(shadowElevation = 1.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
                }
                // Partner avatar
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(partnerName.take(1), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(partnerName, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("在线", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                }
            }
        }

        if (loading) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            }
        } else if (messages.isEmpty()) {
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(80.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Chat, null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("和 $partnerName 开始聊天吧", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("你们可以在这里分享读书心得", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                }
            }
        } else {
            val flatItems = remember(messages) { buildChatItems(messages) }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(items = flatItems, key = { it.key }) { item ->
                    when (item) {
                        is ChatItem.DateSeparator -> {
                            Box(Modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                ) {
                                    Text(
                                        item.label,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        is ChatItem.Message -> {
                            val msg = item.data
                            val senderId = (msg["senderId"] as? Number)?.toLong() ?: 0L
                            val isMe = senderId == userId
                            val content = msg["content"] as? String ?: ""
                            val time = item.time

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                if (!isMe) {
                                    Box(
                                        Modifier.size(32.dp).clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(partnerName.take(1), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                }

                                Column(
                                    horizontalAlignment = if (isMe) Alignment.End else Alignment.Start,
                                    modifier = Modifier.widthIn(max = 260.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(
                                                topStart = 18.dp, topEnd = 18.dp,
                                                bottomStart = if (isMe) 18.dp else 6.dp,
                                                bottomEnd = if (isMe) 6.dp else 18.dp
                                            ))
                                            .background(
                                                if (isMe) Brush.horizontalGradient(sentBubbleColors)
                                                else Brush.horizontalGradient(listOf(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                                ))
                                            )
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            content,
                                            color = if (isMe) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontSize = 15.sp,
                                            lineHeight = 21.sp
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                }

                                if (isMe) {
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier.size(32.dp).clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("我", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Input bar — Douyin style
        Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.weight(1f)
                ) {
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "说点什么...",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }

                // Send button
                val canSend = inputText.isNotBlank() && !sending
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(
                            if (canSend) Brush.horizontalGradient(sentBubbleColors)
                            else Brush.horizontalGradient(listOf(
                                MaterialTheme.colorScheme.surfaceVariant,
                                MaterialTheme.colorScheme.surfaceVariant
                            ))
                        )
                        .clickable(enabled = canSend) {
                            val text = inputText.trim()
                            if (text.isNotEmpty()) {
                                sending = true
                                scope.launch {
                                    val result = repository?.sendMessage(userId, partnerId, text)
                                    if (result != null) {
                                        inputText = ""
                                        messages = repository.getMessages(userId, partnerId)
                                    } else {
                                        sendError = "发送失败，请检查网络后重试"
                                    }
                                    sending = false
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (sending) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Outlined.Send, null,
                            tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
    }
}

private sealed class ChatItem(val key: String) {
    class DateSeparator(val label: String, key: String) : ChatItem(key)
    class Message(val data: Map<String, Any>, val time: String, key: String) : ChatItem(key)
}

/** Build flat list of ChatItems with date separators */
private fun buildChatItems(messages: List<Map<String, Any>>): List<ChatItem> {
    val result = mutableListOf<ChatItem>()
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() - 86400000))
    var lastDate = ""

    for ((index, msg) in messages.withIndex()) {
        val rawTime = msg["sentAt"] as? String ?: ""
        val datePart = rawTime.take(10)
        val label = when (datePart) {
            today -> "今天"
            yesterday -> "昨天"
            else -> datePart
        }
        if (datePart != lastDate) {
            lastDate = datePart
            result.add(ChatItem.DateSeparator(label, "date_$datePart"))
        }
        val time = rawTime.takeLast(5)
        result.add(ChatItem.Message(msg, time, "msg_$index"))
    }
    return result
}
