/**
 * ModernComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含通用的现代化 UI 基础组件，是应用 UI 体系的基石，涵盖：
 * - ModernCard: 统一风格的卡片容器（1dp outlineVariant 边框、0dp 阴影、16dp 圆角）
 * - CardElevation: 卡片标高枚举（当前版本所有标高均为 0dp，扁平设计）
 * - GradientButton: 纯色（无渐变）主要操作按钮，颜色参数以 List 兼容旧调用方
 * - MicroInteractionButton: 按压缩放微交互按钮（按下缩小到 96%）
 * - AppLoadState: 应用加载状态枚举（加载中/空/错误/无网络）
 * - AppStatePanel: 根据加载状态显示对应的图标和文案面板
 * - PullToRefreshWrapper: 下拉刷新包装器
 *
 * 设计规范遵循 DESIGN.md：卡片统一 16dp 圆角、扁平无阴影、1dp hairline 边框。
 */
package com.bookmate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inbox

/**
 * ModernCard — 统一风格的卡片容器
 *
 * 设计规范：
 * - 16dp 圆角
 * - 1dp outlineVariant 边框（hairline border）
 * - 0dp 阴影（扁平设计）
 * - 表面容器色
 * - 可选点击（无涟漪指示器）
 *
 * 这是整个应用中最基础的卡片组件，所有统计卡、信息卡都基于它。
 *
 * @param modifier 应用于卡片的 Modifier
 * @param elevation 卡片标高（目前已统一为 0dp）
 * @param onClick 可选的点击回调
 * @param content 卡片内容
 */
@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    elevation: CardElevation = CardElevation.Small,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    // 1dp 的 outlineVariant 颜色边框，制造微妙的分离感
    val borderMod = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)

    Card(
        modifier = modifier
            .then(borderMod) // 先应用边框
            .then(
                if (onClick != null) {
                    // 可点击时：去除默认涟漪，使用自定义 clickable
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onClick() }
                } else {
                    Modifier
                }
            )
            .clip(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp) // 扁平设计：0dp 阴影
    ) {
        content()
    }
}

/**
 * 卡片标高枚举
 *
 * 当前版本所有标高值均为 0.dp，遵循扁平设计规范。
 * 保留此枚举为未来可能的设计调整提供扩展点。
 */
enum class CardElevation(val value: androidx.compose.ui.unit.Dp) {
    Small(0.dp),
    Medium(0.dp),
    Large(0.dp),
    ExtraLarge(0.dp)
}

/**
 * GradientButton — 纯色强调按钮（兼容旧版命名）
 *
 * 虽然名为 "Gradient" 但当前实现为纯色按钮。
 * [colors] 参数接受 List 以兼容旧版调用方（之前支持多色渐变），
 * 当前仅使用列表中的第一个颜色。
 *
 * @param onClick 点击回调
 * @param modifier 应用于按钮的 Modifier
 * @param colors 颜色列表（仅使用第一个），默认主题主色
 * @param enabled 是否启用
 * @param content 按钮内容
 */
@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(MaterialTheme.colorScheme.primary),
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    // 启用时取第一个颜色，禁用时使用 surfaceVariant
    val bgColor = if (enabled) colors.firstOrNull() ?: MaterialTheme.colorScheme.primary
                 else MaterialTheme.colorScheme.surfaceVariant

    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor)
    ) {
        content()
    }
}

/**
 * MicroInteractionButton — 微交互按钮
 *
 * 按下时缩放到 96%（tween 150ms，无弹跳效果），
 * 松手后恢复 100%。缩放触发基于 pointerInput 的 press 手势检测，
 * 而非 Compose 的默认 indication 系统，因此可以精确控制动画时序。
 *
 * @param onClick 点击回调
 * @param modifier 应用于容器的 Modifier
 * @param containerColor 按钮背景色，默认主题主色
 * @param contentColor 内容颜色，默认 onPrimary
 * @param content 按钮内容
 */
@Composable
fun MicroInteractionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    // 缩放动画：按下 0.96，松开 1.0
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 150),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale) // 应用缩放变换
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .pointerInput(Unit) {
                // 使用 pointerInput 检测 press 手势，控制缩放状态
                detectTapGestures(
                    onPress = {
                        isPressed = true     // 按下：缩放至 96%
                        tryAwaitRelease()    // 等待释放
                        isPressed = false    // 释放：恢复 100%
                    }
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * 应用加载状态枚举
 *
 * 用于统一表示页面/列表的加载状态：
 * - LOADING: 正在加载数据（显示骨架屏/加载动画）
 * - EMPTY: 加载完成但无数据（显示空状态）
 * - ERROR: 加载出错（显示错误信息）
 * - NO_NETWORK: 无网络连接（显示网络错误提示）
 */
enum class AppLoadState {
    LOADING,
    EMPTY,
    ERROR,
    NO_NETWORK
}

/**
 * AppStatePanel — 应用状态面板
 *
 * 根据 [state] 显示不同的图标和文案：
 * - LOADING -> 沙漏图标 + 次要色
 * - EMPTY   -> 收件箱图标 + onSurfaceVariant
 * - ERROR  -> 错误图标 + error 色
 * - NO_NETWORK -> 断网图标 + 主色
 *
 * 非加载状态时可选显示"重试"按钮（调用 [onRetry]）。
 *
 * @param state 当前加载状态
 * @param title 标题文字
 * @param subtitle 副标题/说明文字
 * @param onRetry 重试按钮回调，可选
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun AppStatePanel(
    state: AppLoadState,
    title: String,
    subtitle: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // 根据状态选择图标
    val icon = when (state) {
        AppLoadState.LOADING -> Icons.Outlined.HourglassTop
        AppLoadState.EMPTY -> Icons.Outlined.Inbox
        AppLoadState.ERROR -> Icons.Outlined.ErrorOutline
        AppLoadState.NO_NETWORK -> Icons.Outlined.CloudOff
    }

    // 根据状态选择强调色
    val accent = when (state) {
        AppLoadState.LOADING -> MaterialTheme.colorScheme.secondary
        AppLoadState.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        AppLoadState.ERROR -> MaterialTheme.colorScheme.error
        AppLoadState.NO_NETWORK -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 状态图标
        Icon(icon, null, tint = accent, modifier = Modifier.size(30.dp))
        // 标题
        Text(title, style = MaterialTheme.typography.titleMedium)
        // 副标题/说明
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // 重试按钮（仅在非加载状态时显示）
        if (onRetry != null && state != AppLoadState.LOADING) {
            OutlinedButton(onClick = onRetry) {
                Text("重试", fontSize = 13.sp)
            }
        }
    }
}

/**
 * PullToRefreshWrapper — 下拉刷新包装器
 *
 * 使用 Material 的 pullRefresh API 包装内容，
 * 在内容上方显示 PullRefreshIndicator 指示器。
 *
 * @param isRefreshing 是否正在刷新中
 * @param onRefresh 触发刷新的回调
 * @param modifier 应用于容器的 Modifier
 * @param content 需要支持下拉刷新的内容
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PullToRefreshWrapper(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // 创建下拉刷新状态
    val state = rememberPullRefreshState(isRefreshing, onRefresh)
    Box(modifier.pullRefresh(state)) {
        content()
        // 刷新指示器（顶部居中）
        PullRefreshIndicator(
            refreshing = isRefreshing,
            state = state,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        )
    }
}
