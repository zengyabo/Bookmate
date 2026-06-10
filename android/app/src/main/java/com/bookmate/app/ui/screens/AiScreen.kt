/**
 * AiScreen.kt — BookMate AI 阅读助手聊天页面
 *
 * 本文件实现了用户与 AI 助手进行阅读相关对话的完整 UI。
 * AI 助手是 BookMate 的特色功能，用户可以：
 * - 请求书籍推荐
 * - 分析书中角色
 * - 总结章节内容
 * - 自由提问任何阅读相关问题
 *
 * 页面结构（从上到下）：
 * 1. 顶部工具栏（历史对话、清空对话按钮）
 * 2. 欢迎标题（首次进入时显示）
 * 3. 快捷操作 Chip 行（推荐书籍、分析角色、总结章节）
 * 4. 消息列表（LazyColumn，使用 MarkdownText 渲染 AI 回复）
 * 5. 空聊天提示（无消息时显示引导图文）
 * 6. 打字指示器（AI 回复生成中显示动画）
 * 7. 底部输入栏（文本输入 + 发送按钮）
 *
 * 设计理念：
 * - 类似即时通讯的聊天界面，左侧为 AI 头像，右侧为用户头像
 * - AI 回复支持 Markdown 格式渲染（粗体、斜体、行内代码）
 * - 三种快捷操作帮助降低用户输入门槛
 * - 打字指示器使用三点动画，增强"AI 正在思考"的体验感
 * - 消息列表自动滚动到最新消息
 */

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

/**
 * AI 阅读助手主页面组件
 *
 * 实现完整的 AI 聊天界面，包括欢迎页、快捷操作、消息列表和输入栏。
 * 支持用户与 AI 进行阅读相关的多轮对话。
 *
 * @param messages       聊天消息列表（AiChatUi 包含 role 和 text 字段）
 * @param loading        是否正在等待 AI 回复
 * @param onSend         发送消息的回调，传入用户输入的文本
 * @param onQuickAction  快捷操作的回调，传入预设的提示词文本
 * @param onShowHistory  查看历史对话的回调
 * @param onClearHistory 清空当前对话的回调
 * @param modifier       可选的 Modifier
 */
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
    var input by remember { mutableStateOf("") }  // 输入框文本
    val listState = rememberLazyListState()       // 消息列表滚动状态

    // 新消息到达或 loading 状态变化时，自动滚动到列表底部
    LaunchedEffect(messages.size, loading) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── 顶部工具栏 ──
        // 包含历史对话入口按钮和清空对话按钮（仅在有消息时显示）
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

        // ── 欢迎头部：首次进入且无消息时显示 ──
        if (messages.isEmpty()) {
            WelcomeHeader()
        }

        // ── 快捷操作 Chips：无输入且未加载时显示 ──
        // 提供三个预设操作，降低用户使用门槛
        if (input.isEmpty() && !loading) {
            QuickActionsRow(onQuickAction)
        }

        // ── 消息列表 ──
        // 使用 LazyColumn 实现高效的消息列表，支持大量消息的流畅滚动
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (messages.isEmpty()) {
                item { EmptyChatHint() }  // 无消息时显示引导提示
            } else {
                itemsIndexed(messages, key = { i, _ -> i }) { _, item ->
                    // 根据 role 字段判断消息发送者，"user" 表示用户消息
                    ChatBubble(user = item.role == "user", text = item.text)
                }
            }

            // AI 正在回复中时显示打字动画
            if (loading) {
                item { TypingIndicator() }
            }
        }

        // ── 底部输入栏 ──
        InputBar(
            input = input,
            onInputChange = { input = it },
            onSend = {
                val msg = input.trim()
                if (msg.isNotEmpty()) {
                    onSend(msg)
                    input = ""  // 发送后清空输入框
                }
            },
            loading = loading
        )

        Spacer(Modifier.height(8.dp))
    }
}

/**
 * 欢迎头部组件
 *
 * 在首次进入 AI 页面、尚无对话时展示。包含渐变色标题和功能描述文本，
 * 向用户介绍 AI 助手的能力和用途。
 */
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

/**
 * 快捷操作行组件
 *
 * 横向排列的三个快捷操作 Chip，点击后自动填充预设的 AI 提示词。
 * 预设操作包括：推荐书籍、分析角色、总结章节。
 *
 * @param onQuickAction 点击某个快捷操作时的回调，传入预设提示词
 */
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

/**
 * 快捷操作 Chip 组件
 *
 * 单个快捷操作的 UI 单元，使用 Surface 包裹图标和文字，
 * 带有轻微的表面色调高度以增加立体感。
 *
 * @param title   快捷操作名称
 * @param icon    快捷操作图标
 * @param onClick 点击回调
 */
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

/**
 * 空聊天引导提示组件
 *
 * 在消息列表为空时显示，引导用户开始与 AI 对话。
 * 使用半透明的书籍图标和文字，营造"等待交互"的视觉氛围。
 */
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

/**
 * 聊天气泡组件
 *
 * 渲染单条聊天消息，根据发送者（用户/AI）使用不同的样式：
 * - 用户消息：右对齐，主色背景，白色文字，气泡尖角指向右侧
 * - AI 消息：左对齐，灰色背景，支持 Markdown 渲染，气泡尖角指向左侧
 *
 * @param user true 表示用户发送的消息，false 表示 AI 回复
 * @param text 消息文本内容
 */
@Composable
private fun ChatBubble(user: Boolean, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 1.dp),
        horizontalArrangement = if (user) Arrangement.End else Arrangement.Start
    ) {
        // AI 消息左侧显示机器人头像
        if (!user) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        // 气泡主体：不同圆角形成"小尾巴"指向效果
        Surface(
            Modifier.widthIn(max = 300.dp),  // 限制气泡最大宽度
            shape = if (user) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)  // 右下角为小尖角
                    else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),       // 左下角为小尖角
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
                // AI 消息使用 MarkdownText 渲染，支持粗体、斜体、代码等格式
                MarkdownText(text, Modifier.padding(12.dp))
            }
        }

        // 用户消息右侧显示用户头像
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

// ─────────────────────────────────────────────────────────
// Markdown 渲染相关
// ─────────────────────────────────────────────────────────

/**
 * Markdown 文本渲染组件
 *
 * 将 AI 返回的 Markdown 格式文本解析为富文本样式展示。
 * 目前支持的格式：**粗体**、*斜体*、`行内代码`。
 * 解析结果使用 AnnotatedString 通过 Text 组件渲染。
 *
 * @param text     待解析的 Markdown 文本
 * @param modifier 可选的 Modifier
 */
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

/**
 * Markdown 解析函数
 *
 * 使用正则表达式匹配 **粗体**、*斜体*、`代码` 三种格式，
 * 按出现顺序依次替换为对应的 SpanStyle 样式。
 * 对于未匹配到的普通文本，直接追加到结果中。
 *
 * @param text          原始 Markdown 文本
 * @param codeBackground 行内代码的背景颜色
 * @return 包含样式信息的 AnnotatedString
 */
private fun parseMarkdown(text: String, codeBackground: Color) = buildAnnotatedString {
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    val italicPattern = Regex("""\*(.+?)\*""")
    val codePattern = Regex("""`([^`]+)`""")

    var remaining = text
    while (remaining.isNotEmpty()) {
        val boldMatch = boldPattern.find(remaining)
        val italicMatch = italicPattern.find(remaining)
        val codeMatch = codePattern.find(remaining)

        // 找出所有匹配中最早出现的一个
        val matches = listOfNotNull(
            boldMatch?.let { "bold" to it },
            italicMatch?.let { "italic" to it },
            codeMatch?.let { "code" to it }
        ).sortedBy { it.second.range.first }

        if (matches.isEmpty()) {
            // 没有更多格式匹配，追加剩余文本并结束
            append(remaining)
            break
        }

        val (type, match) = matches.first()

        // 先追加匹配之前的普通文本
        if (match.range.first > 0) {
            append(remaining.substring(0, match.range.first))
        }

        // 根据匹配类型添加对应的样式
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

// ─────────────────────────────────────────────────────────
// 打字指示器
// ─────────────────────────────────────────────────────────

/**
 * 打字指示器组件
 *
 * 当 AI 正在生成回复时显示，模仿即时通讯中"对方正在输入"的效果。
 * 三个圆点依次以不同的延迟执行淡入淡出动画（alpha 0.3 -> 1.0），
 * 每个圆点的延迟间隔 150ms，形成"流水式"的动画效果。
 */
@Composable
private fun TypingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "typing")

    Row(
        Modifier.fillMaxWidth().padding(start = 38.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),  // 气泡状（左下尖角）
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            tonalElevation = 1.dp
        ) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                repeat(3) { i ->
                    val delay = i * 150  // 每个点的动画延迟 150ms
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

// ─────────────────────────────────────────────────────────
// 输入栏
// ─────────────────────────────────────────────────────────

/**
 * 输入栏组件
 *
 * 固定在页面底部的消息输入区域，包含文本输入框和发送按钮。
 * 输入框边框透明（无边框样式），发送按钮在无内容时显示为禁用态。
 * 发送按钮使用圆形渐变背景，与整体风格统一。
 *
 * @param input        当前输入的文本
 * @param onInputChange 文本变化回调
 * @param onSend        发送消息的回调
 * @param loading       是否正在等待 AI 回复（true 时禁用发送）
 */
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
            // 文本输入框：透明背景，无边框，与 Surface 融为一体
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
            // 发送按钮：圆形，输入为空或加载中时显示灰色，否则显示主色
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
