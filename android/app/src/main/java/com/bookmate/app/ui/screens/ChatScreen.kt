/**
 * ChatScreen.kt — BookMate 私信聊天页面
 *
 * 本文件实现了用户之间的私信聊天功能，包含两个核心界面：
 * 1. ConversationListScreen — 对话列表页面（显示所有私信会话）
 * 2. ChatScreen — 聊天界面（与特定用户的对话框）
 *
 * 页面结构：
 *
 * 对话列表页 (ConversationListScreen):
 * 1. 顶部栏（返回按钮 + "消息"标题 + 对话数量）
 * 2. 对话列表（每条显示对方头像、昵称、最后消息、时间、未读徽章）
 * 3. 空状态引导（无对话时）
 * 4. 加载指示器
 *
 * 聊天界面 (ChatScreen):
 * 1. 顶部栏（返回按钮 + 对方头像/昵称 + 在线状态）
 * 2. 消息列表（LazyColumn，支持日期分隔符）
 * 3. 空消息引导（无消息时）
 * 4. 底部输入栏（文本输入 + 发送按钮，抖音风格）
 * 5. Snackbar 提示
 *
 * 设计理念：
 * - 对话时间采用"刚刚/N分钟前/N小时前/MM-dd"的友好格式
 * - 消息气泡采用 IM 风格：自己发送的右对齐主色背景，接收的左对齐灰色背景
 * - 日期分隔符将消息按"今天/昨天/日期"分组
 * - 底部输入栏参考抖音风格：圆角 Surface + 嵌入 TextField + 圆形渐变发送按钮
 * - 发送失败时通过 Snackbar 通知用户
 * - 头像使用渐变色背景 + 首字母
 */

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

// ──────────────────── 对话列表页面 ────────────────────

/**
 * 对话列表页面组件
 *
 * 展示当前用户的所有私信对话，每条对话显示对方的头像（首字母）、
 * 昵称、最后一条消息内容、时间和未读数量角标。
 * 支持从仓库异步加载对话数据。
 *
 * @param userId       当前登录用户的 ID
 * @param onBack       返回上一页的回调
 * @param onChatClick  点击某个对话的回调（跳转到聊天界面），传入对方 ID 和昵称
 * @param repository   数据仓库（用于获取对话列表数据）
 */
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

    /** 异步加载对话列表 */
    suspend fun load() {
        conversations = repository?.getConversations(userId) ?: emptyList()
    }

    // ── 进入页面时加载对话列表 ──
    LaunchedEffect(userId) {
        loading = true
        load()
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ── 顶部栏 ──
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
                // 对话数量统计
                if (conversations.isNotEmpty()) {
                    Text("${conversations.size}个对话", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    Spacer(Modifier.width(12.dp))
                }
            }
        }

        if (loading) {
            // 加载中
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            }
        } else if (conversations.isEmpty()) {
            // ── 空状态：无对话 ──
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
            // ── 对话列表 ──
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

                    // ── 格式化时间显示 ──
                    // 根据时间差转换为"刚刚"/"N分钟前"/"N小时前"/"MM-dd"
                    val timeText = remember(lastTime) {
                        try {
                            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.getDefault())
                            val parsed = sdf.parse(lastTime.take(16))
                            if (parsed != null) {
                                val now = System.currentTimeMillis()
                                val diff = now - parsed.time
                                when {
                                    diff < 60_000 -> "刚刚"           // 1分钟内
                                    diff < 3_600_000 -> "${diff / 60_000}分钟前"  // 1小时内
                                    diff < 86_400_000 -> "${diff / 3_600_000}小时前" // 24小时内
                                    else -> SimpleDateFormat("MM-dd", Locale.getDefault()).format(parsed) // 更早
                                }
                            } else lastTime.take(10)
                        } catch (_: Exception) { lastTime.take(10) }
                    }

                    // ── 对话条目 ──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onChatClick(partnerId, partnerName) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 头像：渐变色圆形背景 + 对方昵称首字母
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
                            // 昵称 + 时间行
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    partnerName,
                                    fontSize = 16.sp,
                                    fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Medium,  // 有未读时加粗
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(timeText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                            }
                            Spacer(Modifier.height(3.dp))
                            // 最后消息 + 未读角标行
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
                                // 未读数量角标：红色圆形背景 + 白色数字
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

                    // 分割线：左侧留出 80dp（头像宽度 + 间距），视觉上对齐内容区域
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

// ──────────────────── 聊天界面 ────────────────────

/**
 * 聊天页面组件
 *
 * 实现与指定用户的实时聊天界面。包含消息列表（含日期分隔）、
 * 输入栏和发送功能。自动将对方消息标记为已读。
 *
 * @param userId      当前登录用户 ID
 * @param partnerId   对话对方的用户 ID
 * @param partnerName 对方的昵称
 * @param onBack      返回上一页的回调
 * @param repository  数据仓库（用于消息收发）
 */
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
    val listState = rememberLazyListState()  // 消息列表滚动状态
    val snackbarHostState = remember { SnackbarHostState() }

    // ── 加载消息并标记已读 ──
    LaunchedEffect(partnerId) {
        loading = true
        messages = repository?.getMessages(userId, partnerId) ?: emptyList()
        loading = false
        repository?.markMessagesRead(userId, partnerId)  // 将对话标记为已读
    }

    // ── 新消息到达时自动滚动到底部 ──
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // 发送者气泡的渐变颜色（主色 -> 主色 85% 透明度）
    val sentBubbleColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    )

    // 显示发送错误 Snackbar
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
        // ── 顶部栏：对方信息 + 返回 ──
        Surface(shadowElevation = 1.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurface)
                }
                // 对方头像：渐变色 + 首字母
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
            // 加载中
            Box(Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(strokeWidth = 2.dp)
            }
        } else if (messages.isEmpty()) {
            // ── 无消息引导 ──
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
            // ── 消息列表 ──
            val flatItems = remember(messages) { buildChatItems(messages) }
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(items = flatItems, key = { it.key }) { item ->
                    when (item) {
                        // 日期分隔符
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
                        // 消息气泡
                        is ChatItem.Message -> {
                            val msg = item.data
                            val senderId = (msg["senderId"] as? Number)?.toLong() ?: 0L
                            val isMe = senderId == userId  // 判断是否为当前用户发送
                            val content = msg["content"] as? String ?: ""
                            val time = item.time

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                // 接收的消息：左侧显示对方头像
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
                                    modifier = Modifier.widthIn(max = 260.dp)  // 气泡最大宽度限制
                                ) {
                                    // 消息气泡
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(
                                                topStart = 18.dp, topEnd = 18.dp,
                                                bottomStart = if (isMe) 18.dp else 6.dp,   // 接收消息：左下小尖角
                                                bottomEnd = if (isMe) 6.dp else 18.dp        // 发送消息：右下小尖角
                                            ))
                                            .background(
                                                if (isMe) Brush.horizontalGradient(sentBubbleColors)  // 发送：主色渐变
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
                                    // 消息时间
                                    Text(time, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                                }

                                // 发送的消息：右侧显示"我"的头像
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

        // ── 底部输入栏（抖音风格） ──
        Surface(shadowElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 文本输入区域：圆角 Surface 包裹 TextField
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
                            focusedIndicatorColor = Color.Transparent,    // 隐藏底部指示线
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                }

                // ── 发送按钮 ──
                val canSend = inputText.isNotBlank() && !sending  // 可发送条件：有内容且未在发送中
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape)
                        .background(
                            if (canSend) Brush.horizontalGradient(sentBubbleColors)  // 可发送：渐变主色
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
                                        // 发送成功后刷新消息列表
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
                        // 发送中显示加载动画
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

// ──────────────────── 聊天数据模型 ────────────────────

/**
 * 聊天列表项的密封类
 *
 * 将原始消息列表转换为带日期分隔符的扁平列表。
 * 每个消息被包装为 Message 类型，日期变化处插入 DateSeparator 类型。
 */
private sealed class ChatItem(val key: String) {
    /** 日期分隔符（如"今天"、"昨天"、"2024-01-15"） */
    class DateSeparator(val label: String, key: String) : ChatItem(key)
    /** 单条消息（含原始数据和格式化时间） */
    class Message(val data: Map<String, Any>, val time: String, key: String) : ChatItem(key)
}

/**
 * 构建带有日期分隔符的扁平聊天列表
 *
 * 遍历消息列表，每当日期发生变化时在对应位置插入 DateSeparator。
 * 日期标签会根据与今天的相对位置自动转换为"今天"/"昨天"/原始日期格式。
 *
 * @param messages 原始消息列表（每条消息为 Map，包含 content、senderId、sentAt 等字段）
 * @return 带有日期分隔符的扁平 ChatItem 列表
 */
private fun buildChatItems(messages: List<Map<String, Any>>): List<ChatItem> {
    val result = mutableListOf<ChatItem>()
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis() - 86400000))
    var lastDate = ""

    for ((index, msg) in messages.withIndex()) {
        val rawTime = msg["sentAt"] as? String ?: ""
        val datePart = rawTime.take(10)  // 取日期部分（yyyy-MM-dd）
        val label = when (datePart) {
            today -> "今天"
            yesterday -> "昨天"
            else -> datePart
        }
        // 日期变化时插入分隔符
        if (datePart != lastDate) {
            lastDate = datePart
            result.add(ChatItem.DateSeparator(label, "date_$datePart"))
        }
        val time = rawTime.takeLast(5)  // 取时间部分（HH:mm）
        result.add(ChatItem.Message(msg, time, "msg_$index"))
    }
    return result
}
