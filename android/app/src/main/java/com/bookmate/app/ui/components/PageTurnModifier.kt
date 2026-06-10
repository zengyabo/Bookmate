/**
 * PageTurnModifier.kt — BookMate 社交阅读平台
 *
 * 本文件实现翻页过渡动画的核心逻辑，提供两种翻页方式：
 *
 * 1. pageTurnTransitionSpec: 基于 AnimatedContent 的翻页过渡规格
 *    - 结合水平滑动、淡入淡出、缩放的复合动画
 *    - 适用于 AnimatedContent 的 transitionSpec 参数
 *    - 前进（forward=true）：旧页面滑出至左侧，新页面从右侧进入
 *    - 后退（forward=false）：方向相反
 *
 * 2. PageFlipContainer: 3D 页面翻转容器
 *    - 使用 graphicsLayer rotationY + cameraDistance 实现真正的 3D 翻转
 *    - 以左边缘（前进）或右边缘（后退）为轴旋转
 *    - 翻转时在折页边缘绘制渐变阴影，增强立体感
 *
 * 这两种效果为阅读器的翻页体验提供了不同的视觉风格：
 * slideIn/slideOut 方式适合快速翻阅，3D flip 方式更贴近纸质书的物理感。
 */
package com.bookmate.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

/**
 * 翻页过渡规格函数
 *
 * 为 AnimatedContent 提供翻页过渡动画的 transitionSpec。
 * 组合了三种动画效果：
 * 1. 水平滑动（slideInHorizontally/slideOutHorizontally）：滑入滑出距离为半屏宽
 * 2. 淡入淡出（fadeIn/fadeOut）：进入淡入 300ms，退出淡出 200ms
 * 3. 缩放（scaleIn/scaleOut）：进入从 94% 放大，退处缩至 94%
 *
 * 动画总时长 400ms，使用 EaseInOutCubic 缓动曲线，营造自然的翻页感。
 *
 * @param forward 翻页方向：true = 前进（向后翻），false = 后退（向前翻）
 * @return AnimatedContentTransitionScope 的 ContentTransform 规格
 */
fun pageTurnTransitionSpec(
    forward: Boolean
): (AnimatedContentTransitionScope<Int>.() -> ContentTransform) = {
    // 方向系数：1 = 前进（从右进入），-1 = 后退（从左进入）
    val dir = if (forward) 1 else -1

    // 入场动画：水平滑入 + 淡入 + 缩放放大
    (slideInHorizontally(animationSpec = tween(400, easing = EaseInOutCubic)) { width ->
        dir * (width / 2) // 滑入距离 = 半屏宽，制造翻开效果
    } + fadeIn(animationSpec = tween(300, easing = LinearEasing))
        + scaleIn(initialScale = 0.94f, animationSpec = tween(400, easing = EaseInOutCubic))) togetherWith
        // 出场动画：水平滑出 + 淡出 + 缩放缩小
        (slideOutHorizontally(animationSpec = tween(400, easing = EaseInOutCubic)) { width ->
            -dir * (width / 2) // 滑出方向与入场相反
        } + fadeOut(animationSpec = tween(200, easing = LinearEasing))
        + scaleOut(targetScale = 0.94f, animationSpec = tween(400, easing = EaseInOutCubic)))
}

/**
 * 3D 页面翻转容器
 *
 * 使用 graphicsLayer 的 rotationY 变换实现真实的 3D 翻页效果。
 * 页面以左边缘（前进）或右边缘（后退）为轴旋转，模拟纸质书的翻页体验。
 *
 * 关键实现细节：
 * - cameraDistance = 12 * density：确保透视变换合理
 * - transformOrigin 偏移到翻页边缘（前进=左边缘，后退=右边缘）
 * - 翻转起始角度为 ±90°（完全侧面），动画过渡到 0°（正面）
 * - drawRect 在折叠边缘绘制渐变阴影，增强立体感和翻页的方向性
 *
 * 动画时长 450ms，EaseInOutCubic 缓动，与 slide 翻页风格保持一致。
 *
 * @param pageIndex 当前页码（用于触发重新动画）
 * @param forward 翻页方向：true = 前进，false = 后退
 * @param modifier 应用于容器的 Modifier
 * @param content 页面内容
 */
@Composable
fun PageFlipContainer(
    pageIndex: Int,
    forward: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // Y轴旋转角度动画控制器，初始值为 ±90°（侧面状态）
    val rotationYAnim = remember { Animatable(if (forward) -90f else 90f) }
    val currentRotationY by rotationYAnim.asState()

    // 页码变化时触发翻页动画
    LaunchedEffect(pageIndex) {
        rotationYAnim.snapTo(if (forward) -90f else 90f) // 瞬间切到侧面
        rotationYAnim.animateTo(
            targetValue = 0f, // 动画过渡到正面
            animationSpec = tween(450, easing = EaseInOutCubic)
        )
    }

    Box(
        modifier = modifier
            .clipToBounds() // 防止旋转时内容超出边界
            .graphicsLayer {
                rotationY = currentRotationY // 应用 Y 轴旋转
                cameraDistance = 12f * density // 12 倍密度作为相机距离，制造自然透视
                // 变换原点偏移到翻页边缘
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (forward) 0f else 1f, // 前进=左边缘为轴，后退=右边缘为轴
                    pivotFractionY = 0.5f // Y 轴居中
                )
            }
            .drawWithContent {
                drawContent() // 先绘制内容
                // 在折叠边缘绘制渐变阴影
                val shadowWidth = size.width * 0.08f // 阴影宽度为页面宽度的 8%
                // 阴影透明度：旋转角度越大（越接近侧面），阴影越深（最多 0.6）
                val shadowAlpha = (1f - abs(currentRotationY / 90f)).coerceIn(0f, 0.6f)
                val x = if (forward) 0f else size.width - shadowWidth // 阴影起始位置

                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = shadowAlpha),
                            Color.Black.copy(alpha = 0f) // 向远处渐隐
                        ),
                        startX = if (forward) x else x + shadowWidth,
                        endX = if (forward) x + shadowWidth else x
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(shadowWidth, size.height)
                )
            }
    ) {
        content()
    }
}
