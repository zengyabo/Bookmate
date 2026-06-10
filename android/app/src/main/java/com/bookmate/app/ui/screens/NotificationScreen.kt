/**
 * 通知中心屏幕
 *
 * 该文件定义了 BookMate 应用中"通知中心"功能的所有 UI 组件。
 * 用户可查看互动提醒（关注、点赞、评论、推荐、好友请求等），
 * 标记单条或全部为已读，以及删除通知。
 * 主要组件包括：
 * - NotificationScreen: 通知列表主屏幕
 * - NotificationItem: 单条通知卡片
 * - 辅助函数：getNotificationIcon, getNotificationBgColor, getNotificationIconColor, formatTime
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.NotificationDto
import com.bookmate.app.ui.components.EmptyNotifications
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 通知中心主屏幕
 *
 * 展示用户所有通知的列表。未读通知使用 primaryContainer 背景色区分，
 * 每条通知右上角有蓝色小圆点表示未读。顶部支持"全部已读"操作。
 * 每条通知点击标记为已读并可触发回调（如跳转）。
 *
 * @param notifications 通知数据列表
 * @param unreadCount 未读通知总数，用于控制"全部已读"按钮显示
 * @param onBack 返回上一页的回调
 * @param onMarkAllRead 标记全部为已读的回调
 * @param onMarkRead 标记单条为已读的回调，参数为通知 ID
 * @param onDelete 删除单条通知的回调，参数为通知 ID
 * @param onRefresh 刷新通知列表的回调
 * @param onNotificationClick 点击通知的回调，参数为通知数据（如跳转到对应内容）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    notifications: List<NotificationDto>,
    unreadCount: Long,
    onBack: () -> Unit,
    onMarkAllRead: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onRefresh: () -> Unit,
    onNotificationClick: ((NotificationDto) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部导航栏：标题 + "全部已读"按钮（仅在有未读时显示）
        TopAppBar(
            title = { Text("通知中心") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            actions = {
                if (unreadCount > 0) {
                    TextButton(onClick = {
                        // 在 IO 线程执行全部已读操作
                        scope.launch(Dispatchers.IO) {
                            onMarkAllRead()
                        }
                    }) {
                        Text("全部已读")
                    }
                }
            }
        )

        if (notifications.isEmpty()) {
            // 空状态：使用专门的空通知组件
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyNotifications(
                    title = "暂无通知",
                    subtitle = "暂时没有新的互动提醒"
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 顶部刷新按钮
                item {
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("点击刷新")
                    }
                }
                // 通知列表
                items(notifications) { notification ->
                    NotificationItem(
                        notification = notification,
                        onMarkRead = { onMarkRead(notification.id) },
                        onDelete = { onDelete(notification.id) },
                        onClick = { onNotificationClick?.invoke(notification) }
                    )
                }
            }
        }
    }
}

/**
 * 单条通知条目卡片
 *
 * 展示通知类型图标（圆形彩色背景）、内容、时间、未读标记和删除按钮。
 * 点击整张卡片标记为已读并触发跳转回调。
 * 未读通知使用 primaryContainer 背景色，已读使用 surface 背景色。
 *
 * @param notification 通知数据
 * @param onMarkRead 标记为已读的回调
 * @param onDelete 删除通知的回调
 * @param onClick 点击通知的回调（标记已读后触发）
 */
@Composable
fun NotificationItem(
    notification: NotificationDto,
    onMarkRead: () -> Unit,
    onDelete: () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                // 点击时先标记已读，再触发跳转
                onMarkRead()
                onClick?.invoke()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            // 未读通知用 primaryContainer 突出显示
            containerColor = if (notification.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // 主内容行：图标 + 内容/时间 + 未读标记
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 通知类型图标：圆形背景，颜色根据通知类型变化
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(getNotificationBgColor(notification.type)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            getNotificationIcon(notification.type),
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = getNotificationIconColor(notification.type)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(notification.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatTime(notification.createdAt), // 格式化时间显示
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // 未读蓝点标记
                if (!notification.isRead) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            // 删除按钮：右对齐
            Row(horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("删除", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * 根据通知类型返回对应的图标
 *
 * - "follow" -> 添加好友图标（关注）
 * - "like" -> 爱心图标（点赞）
 * - "comment" -> 对话气泡（评论）
 * - "recommend" -> 魔法星（推荐）
 * - "buddy_request"/"buddy_accepted"/"buddy_declined" -> 人物图标（好友相关）
 * - 其他 -> 信息图标（默认）
 *
 * @param type 通知类型字符串
 * @return 对应的 Material Icon
 */
private fun getNotificationIcon(type: String) = when (type) {
    "follow" -> Icons.Outlined.PersonAdd
    "like" -> Icons.Outlined.Favorite
    "comment" -> Icons.Outlined.ChatBubble
    "recommend" -> Icons.Outlined.AutoAwesome
    "buddy_request", "buddy_accepted", "buddy_declined" -> Icons.Outlined.People
    "buddy" -> Icons.Outlined.People
    else -> Icons.Outlined.Info
}

/**
 * 根据通知类型返回图标背景色
 *
 * 不同类型使用不同的半透明背景色以快速区分通知类别。
 *
 * @param type 通知类型字符串
 * @return 对应的半透明背景色
 */
@Composable
private fun getNotificationBgColor(type: String) = when (type) {
    "follow" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    "like" -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    "comment" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    "recommend" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
    "buddy_request", "buddy_accepted" -> Color(0xFFFFB74D).copy(alpha = 0.20f) // 暖橙色
    "buddy_declined" -> MaterialTheme.colorScheme.surfaceVariant
    "buddy" -> Color(0xFFFFB74D).copy(alpha = 0.15f)
    else -> MaterialTheme.colorScheme.surfaceVariant
}

/**
 * 根据通知类型返回图标颜色
 *
 * @param type 通知类型字符串
 * @return 对应的图标颜色
 */
@Composable
private fun getNotificationIconColor(type: String) = when (type) {
    "follow" -> MaterialTheme.colorScheme.primary
    "like" -> MaterialTheme.colorScheme.error
    "comment" -> MaterialTheme.colorScheme.primary
    "recommend" -> MaterialTheme.colorScheme.secondary
    "buddy_request", "buddy_accepted" -> Color(0xFFE65100) // 深橙色
    "buddy_declined" -> MaterialTheme.colorScheme.onSurfaceVariant
    "buddy" -> Color(0xFFE65100)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * 格式化时间戳字符串
 *
 * 将 ISO 格式的时间戳（如 "2024-01-15T14:30:00"）转换为
 * 更友好的显示格式 "2024-01-15 14"。
 * 如果解析失败则返回原始字符串。
 *
 * @param timestamp ISO 格式的时间戳
 * @return 格式化后的时间字符串，格式为 "YYYY-MM-DD HH"
 */
private fun formatTime(timestamp: String): String {
    return try {
        val parts = timestamp.split("T")
        if (parts.size >= 2) {
            val datePart = parts[0] // 日期部分
            val timePart = parts[1].substringBefore(":") // 只取小时部分
            "$datePart $timePart"
        } else {
            timestamp // 无法解析时返回原值
        }
    } catch (e: Exception) {
        timestamp
    }
}
