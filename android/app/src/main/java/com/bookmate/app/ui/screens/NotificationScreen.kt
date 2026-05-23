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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                com.bookmate.app.ui.components.AppStatePanel(
                    state = com.bookmate.app.ui.components.AppLoadState.EMPTY,
                    title = "暂无通知",
                    subtitle = "暂时没有新的互动提醒",
                    onRetry = onRefresh
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                onMarkRead()
                onClick?.invoke()
            },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.isRead) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            formatTime(notification.createdAt),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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

private fun getNotificationIcon(type: String) = when (type) {
    "follow" -> Icons.Outlined.PersonAdd
    "like" -> Icons.Outlined.Favorite
    "comment" -> Icons.Outlined.ChatBubble
    "recommend" -> Icons.Outlined.AutoAwesome
    "buddy_request", "buddy_accepted", "buddy_declined" -> Icons.Outlined.People
    "buddy" -> Icons.Outlined.People
    else -> Icons.Outlined.Info
}

@Composable
private fun getNotificationBgColor(type: String) = when (type) {
    "follow" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    "like" -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    "comment" -> MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
    "recommend" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
    "buddy_request", "buddy_accepted" -> Color(0xFFFFB74D).copy(alpha = 0.20f)
    "buddy_declined" -> MaterialTheme.colorScheme.surfaceVariant
    "buddy" -> Color(0xFFFFB74D).copy(alpha = 0.15f)
    else -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
private fun getNotificationIconColor(type: String) = when (type) {
    "follow" -> MaterialTheme.colorScheme.primary
    "like" -> MaterialTheme.colorScheme.error
    "comment" -> MaterialTheme.colorScheme.primary
    "recommend" -> MaterialTheme.colorScheme.secondary
    "buddy_request", "buddy_accepted" -> Color(0xFFE65100)
    "buddy_declined" -> MaterialTheme.colorScheme.onSurfaceVariant
    "buddy" -> Color(0xFFE65100)
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

private fun formatTime(timestamp: String): String {
    return try {
        val parts = timestamp.split("T")
        if (parts.size >= 2) {
            val datePart = parts[0]
            val timePart = parts[1].substringBefore(":")
            "$datePart $timePart"
        } else {
            timestamp
        }
    } catch (e: Exception) {
        timestamp
    }
}
