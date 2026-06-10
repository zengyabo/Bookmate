/**
 * EmptyStateComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含各功能模块的"空状态"界面组件，用于在各列表/页面无数据时
 * 提供友好的视觉反馈和引导操作。包含：
 * - EmptyShelf: 书架为空
 * - EmptyNotifications: 无通知
 * - EmptySearch: 无搜索结果
 * - EmptyCommunity: 社区无动态
 * - EmptyBookmarks: 无书签笔记
 * - EmptyFavorites: 无收藏
 *
 * 所有空状态组件共享同一个 EmptyStateBase 基础布局：
 * 中间浮动图标区域（带装饰动画插图）+ 标题 + 描述 + 可选操作按钮。
 * 每个空状态都有独特的微动画装饰元素，增强视觉趣味性。
 */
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

/**
 * 书架空状态组件
 *
 * 当用户书架无书籍时显示，引导用户去发现好书。
 * 装饰元素为一个摇摆的书堆插图，主题色为主色。
 *
 * @param title 标题文字，默认 "书架空空如也"
 * @param subtitle 副标题文字，默认引导用户发现好书
 * @param onAction 操作按钮点击回调，可选
 * @param actionLabel 操作按钮文字，默认 "发现好书"
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 通知空状态组件
 *
 * 当用户没有任何通知时显示。
 * 装饰元素为摆动铃铛插图，主题色为次要色。
 *
 * @param title 标题文字，默认 "暂无通知"
 * @param subtitle 副标题文字
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 搜索空状态组件
 *
 * 当搜索结果为空时显示，提示用户调整搜索关键词。
 * 装饰元素为脉冲放大的搜索点插图，主题色为第三色。
 *
 * @param title 标题文字，默认 "没有找到相关内容"
 * @param subtitle 副标题文字
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 社区空状态组件
 *
 * 当社区没有任何动态时显示，鼓励用户成为第一个分享者。
 * 装饰元素为横向移动的写作笔触插图，主题色为主色。
 *
 * @param title 标题文字，默认 "还没有动态"
 * @param subtitle 副标题文字
 * @param onAction 操作按钮点击回调，可选
 * @param actionLabel 操作按钮文字，默认 "发布动态"
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 书签空状态组件
 *
 * 当用户没有书签笔记时显示，引导用户在阅读时添加书签。
 * 装饰元素为上下浮动的书签插图，主题色为第三色。
 *
 * @param title 标题文字，默认 "暂无书签笔记"
 * @param subtitle 副标题文字
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 收藏空状态组件
 *
 * 当用户无收藏内容时显示。
 * 装饰元素为心跳缩放的爱心插图，主题色为柔和的玫瑰红。
 *
 * @param title 标题文字，默认 "暂无收藏"
 * @param subtitle 副标题文字
 * @param modifier 应用于容器的 Modifier
 */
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

/**
 * 空状态基础布局组件（内部使用）
 *
 * 所有空状态组件的公共实现。包含：
 * - 浮动动画容器（带装饰性背景圆环和半透明图标）
 * - 自定义装饰插图（每个空状态独特）
 * - 标题文字
 * - 副标题描述文字
 * - 可选的操作按钮（带图标）
 *
 * 图标区域整体做上下浮动动画，营造轻盈的空状态氛围。
 *
 * @param icon Material 图标
 * @param title 标题文字
 * @param subtitle 副标题文字
 * @param onAction 操作按钮回调，可选
 * @param actionLabel 操作按钮标签
 * @param accentColor 强调色，用于图标、按钮和装饰元素
 * @param modifier 应用于根容器的 Modifier
 * @param decoration 自定义装饰 Composable
 */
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
    // 整个图标区域上下浮动的动画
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
        // 浮动图标区域
        Box(
            modifier = Modifier
                .size(160.dp)
                .graphicsLayer { translationY = floatAnim }, // 上下浮动
            contentAlignment = Alignment.Center
        ) {
            // 装饰性背景大圆
            Box(
                Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.08f))
            )
            // 装饰性背景中圆（内层半透明圆）
            Box(
                Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.05f))
            )
            // 主图标
            Icon(
                icon,
                contentDescription = null,
                tint = accentColor.copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp)
            )
            // 特定的装饰动画元素（如书堆、铃铛等）
            decoration()
        }

        Spacer(Modifier.height(24.dp))

        // 标题
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(Modifier.height(8.dp))

        // 副标题描述
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp
        )

        // 可选操作按钮（带 + 图标）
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

// ── 以下为各空状态专用的动画装饰插图 ──

/**
 * 书堆装饰插图 - 用于书架空状态
 * 模拟一本小书堆在图标区域右下角轻微摇摆
 */
@Composable
private fun BookStackIllustration() {
    // 摇摆动画
    val sway by rememberInfiniteTransition(label = "sway").animateFloat(
        initialValue = -3f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1800, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "swayA"
    )
    Box(Modifier.offset(x = 55.dp, y = (-35).dp).graphicsLayer { rotationZ = sway }) {
        Box(Modifier.size(28.dp, 36.dp).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)))
    }
}

/**
 * 铃铛装饰插图 - 用于通知空状态
 * 铃铛在右上角左右摆动，模拟响铃效果
 */
@Composable
private fun BellIllustration() {
    // 摆动动画（快速，营造铃铛感）
    val ring by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = -8f, targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(600, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "ringA"
    )
    Box(Modifier.offset(x = 50.dp, y = (-30).dp).graphicsLayer { rotationZ = ring }) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)))
    }
}

/**
 * 搜索装饰插图 - 用于搜索空状态
 * 圆形在右下角脉冲放大缩小，模拟搜索雷达效果
 */
@Composable
private fun SearchIllustration() {
    // 脉冲缩放动画
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.6f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "pulseA"
    )
    Box(Modifier.offset(x = 52.dp, y = (-32).dp).scale(pulse)) {
        Box(Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)))
    }
}

/**
 * 写作装饰插图 - 用于社区空状态
 * 横向矩形条在图标区域上下移动，模拟书写笔触
 */
@Composable
private fun WritingIllustration() {
    // 横向平移动画
    val draw by rememberInfiniteTransition(label = "draw").animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(800, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "drawA"
    )
    Box(Modifier.offset(x = 48.dp, y = (-28).dp)) {
        Box(Modifier.offset(x = draw.dp).size(24.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)))
    }
}

/**
 * 书签装饰插图 - 用于书签空状态
 * 纵向矩形条上下浮动，模拟书签在页面间移动
 */
@Composable
private fun BookmarkIllustration() {
    // 上下浮动动画
    val bob by rememberInfiniteTransition(label = "bob").animateFloat(
        initialValue = 0f, targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1500, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "bobA"
    )
    Box(Modifier.offset(x = 50.dp, y = (bob - 40).dp)) {
        Box(Modifier.size(8.dp, 22.dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 4.dp)).background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)))
    }
}

/**
 * 爱心装饰插图 - 用于收藏空状态
 * 心形圆点做心跳式缩放动画（从中心缩放）
 */
@Composable
private fun HeartIllustration() {
    // 心跳缩放动画
    val beat by rememberInfiniteTransition(label = "beat").animateFloat(
        initialValue = 0.85f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(700, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "beatA"
    )
    Box(Modifier.offset(x = 48.dp, y = (-30).dp).graphicsLayer { scaleX = beat; scaleY = beat; transformOrigin = TransformOrigin(0.5f, 0.5f) }) {
        Box(Modifier.size(18.dp).clip(CircleShape).background(Color(0xFFC55A6A).copy(alpha = 0.15f)))
    }
}
