package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun EmptyShelf(
    title: String = "书架空空如也",
    subtitle: String = "去发现好书，开启你的阅读之旅吧",
    onAction: (() -> Unit)? = null,
    actionLabel: String = "发现好书",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.AutoStories,
        title = title,
        subtitle = subtitle,
        onAction = onAction,
        actionLabel = actionLabel,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier,
        decoration = { BookStackIllustration() }
    )
}

@Composable
fun EmptyNotifications(
    title: String = "暂无通知",
    subtitle: String = "当有新消息时，会在这里显示",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.NotificationsNone,
        title = title,
        subtitle = subtitle,
        accentColor = MaterialTheme.colorScheme.secondary,
        modifier = modifier,
        decoration = { BellIllustration() }
    )
}

@Composable
fun EmptySearch(
    title: String = "没有找到相关内容",
    subtitle: String = "试试调整搜索关键词",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.SearchOff,
        title = title,
        subtitle = subtitle,
        accentColor = MaterialTheme.colorScheme.tertiary,
        modifier = modifier,
        decoration = { SearchIllustration() }
    )
}

@Composable
fun EmptyCommunity(
    title: String = "还没有动态",
    subtitle: String = "成为第一个分享阅读感悟的人吧",
    onAction: (() -> Unit)? = null,
    actionLabel: String = "发布动态",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.EditNote,
        title = title,
        subtitle = subtitle,
        onAction = onAction,
        actionLabel = actionLabel,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier,
        decoration = { WritingIllustration() }
    )
}

@Composable
fun EmptyBookmarks(
    title: String = "暂无书签笔记",
    subtitle: String = "阅读时添加书签和笔记，方便回顾",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.BookmarkBorder,
        title = title,
        subtitle = subtitle,
        accentColor = MaterialTheme.colorScheme.tertiary,
        modifier = modifier,
        decoration = { BookmarkIllustration() }
    )
}

@Composable
fun EmptyFavorites(
    title: String = "暂无收藏",
    subtitle: String = "收藏喜欢的书籍和动态",
    modifier: Modifier = Modifier
) {
    EmptyStateBase(
        icon = Icons.Outlined.FavoriteBorder,
        title = title,
        subtitle = subtitle,
        accentColor = Color(0xFFC55A6A),
        modifier = modifier,
        decoration = { HeartIllustration() }
    )
}

@Composable
internal fun EmptyStateBase(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onAction: (() -> Unit)? = null,
    actionLabel: String = "",
    accentColor: Color,
    modifier: Modifier = Modifier,
    decoration: @Composable () -> Unit = {}
) {
    val floatAnim by rememberInfiniteTransition(label = "float").animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "floatY"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .graphicsLayer { translationY = floatAnim },
            contentAlignment = Alignment.Center
        ) {
            // Decorative background circle
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.08f))
            )
            // Secondary ring
            Box(
                Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.05f))
            )
            // Icon
            Icon(
                icon,
                contentDescription = null,
                tint = accentColor.copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp)
            )
            // Decorative element
            decoration()
        }

        Spacer(Modifier.height(24.dp))

        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(8.dp))

        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        if (onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(actionLabel, color = Color.White)
            }
        }
    }
}

// ── Animated decorative illustrations ──

@Composable
private fun BookStackIllustration() {
    val sway by rememberInfiniteTransition(label = "sway").animateFloat(
        initialValue = -3f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "swayA"
    )
    Box(Modifier.offset(x = 55.dp, y = (-35).dp).graphicsLayer { rotationZ = sway }) {
        Box(Modifier.size(28.dp, 36.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)))
    }
}

@Composable
private fun BellIllustration() {
    val ring by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(600, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "ringA"
    )
    Box(Modifier.offset(x = 50.dp, y = (-30).dp).graphicsLayer { rotationZ = ring }) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)))
    }
}

@Composable
private fun SearchIllustration() {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "pulseA"
    )
    Box(Modifier.offset(x = 52.dp, y = (-32).dp).scale(pulse)) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)))
    }
}

@Composable
private fun WritingIllustration() {
    val draw by rememberInfiniteTransition(label = "draw").animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(800, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "drawA"
    )
    Box(Modifier.offset(x = 48.dp, y = (-28).dp)) {
        Box(Modifier.offset(x = draw.dp).size(24.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)))
    }
}

@Composable
private fun BookmarkIllustration() {
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "bobA"
    )
    Box(Modifier.offset(x = 50.dp, y = (bob - 40).dp)) {
        Box(Modifier.size(8.dp, 22.dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 4.dp)).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)))
    }
}

@Composable
private fun HeartIllustration() {
    val beat by rememberInfiniteTransition(label = "beat").animateFloat(
        initialValue = 0.85f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(700, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "beatA"
    )
    Box(Modifier.offset(x = 48.dp, y = (-30).dp).graphicsLayer { scaleX = beat; scaleY = beat; transformOrigin = TransformOrigin(0.5f, 0.5f) }) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFFC55A6A).copy(alpha = 0.15f)))
    }
}
