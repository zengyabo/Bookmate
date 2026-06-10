/**
 * AI 对话历史屏幕
 *
 * 该文件定义了 BookMate 应用中查看和管理 AI 对话历史的 UI 组件。
 * 用户可以查看所有历史对话会话，点击进入会话详情，删除不需要的会话，
 * 或创建新的 AI 对话。
 *
 * 主要组件包括：
 * - AiSessionUi: AI 会话的 UI 数据模型
 * - AiHistoryScreen: AI 对话历史主屏幕
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * AI 对话会话的 UI 数据模型
 *
 * @param id 会话唯一标识符
 * @param title 会话标题（如首条消息摘要）
 * @param lastMessage 最后一条消息的预览文本
 * @param messageCount 该会话的消息总数
 * @param updatedAt 最后更新时间
 */
data class AiSessionUi( val id: Long, val title: String, val lastMessage: String, val messageCount: Int, val updatedAt: String )

/**
 * AI 对话历史主屏幕
 *
 * 以列表形式展示所有历史 AI 对话会话。
 * 空状态提示用户开始新对话，列表状态支持点击查看、删除操作。
 * 顶栏右侧提供"新建对话"按钮。
 *
 * @param sessions AI 会话列表
 * @param onBack 返回回调
 * @param onSessionClick 点击会话卡片时的回调，参数为会话 ID
 * @param onDeleteSession 删除会话的回调，参数为会话 ID
 * @param onNewSession 创建新对话的回调
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiHistoryScreen(
    sessions: List<AiSessionUi>,
    onBack: () -> Unit,
    onSessionClick: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onNewSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏：标题 + 新建按钮
        TopAppBar(
            title = { Text("AI 对话历史") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
                IconButton(onClick = onNewSession) {
                    Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.primary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        if (sessions.isEmpty()) {
            // 空状态：提示没有对话历史，引导开始新对话
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        "暂无对话历史",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Button(onClick = onNewSession) {
                        Text("开始新对话")
                    }
                }
            }
        } else {
            // 会话列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(sessions) { session ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSessionClick(session.id) }, // 点击进入会话详情
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 标题行：会话标题 + 更新时间
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        session.title,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        session.updatedAt,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                                // 最后一条消息预览（最多2行）
                                if (session.lastMessage.isNotEmpty()) {
                                    Text(
                                        session.lastMessage,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 20.sp
                                    )
                                }
                                // 底部行：消息数 + 删除按钮
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Outlined.ChatBubbleOutline,
                                            null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                                "${session.messageCount} 条消息",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                            )
                                    }
                                    // 删除按钮：红色图标
                                    IconButton(
                                        onClick = { onDeleteSession(session.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
