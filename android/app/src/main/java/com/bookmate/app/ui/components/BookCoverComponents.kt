/**
 * BookCoverComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含图书封面展示相关的 Composable 组件，涵盖：
 * - 3D 翻转图书封面 (BookCover3D)：点击后绕 Y 轴旋转显示背面信息
 * - 倾斜卡片 (TiltCard)：跟随手指拖拽产生 3D 倾斜效果
 * - 视差卡片 (ParallaxCard)：根据滚动偏移实现视差位移和缩放
 * - 封面堆叠效果 (StackedBookCovers)：多本书封面层叠展示
 *
 * 这些组件运用 graphicsLayer 的 3D 变换能力（rotationY、cameraDistance），
 * 配合阴影和动画，为图书展示提供沉浸式的交互体验。
 */
package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import kotlin.math.abs
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 3D 图书封面组件
 *
 * 点击封面后会绕 Y 轴旋转 180 度，展示背面（书名或提示文字）。
 * 配合阴影偏移动画，模拟真实的 3D 翻书效果。
 * 使用 cameraDistance 控制透视距离，实现逼真的 3D 视觉效果。
 *
 * @param imageUrl 图书封面的图片 URL
 * @param modifier 应用于容器的 Modifier
 * @param onClick 点击回调，同时也会触发放翻转动画
 * @param title 书名，翻转后显示在背面
 * @param showTitle 是否在背面显示书名
 */
@Composable
fun BookCover3D(
    imageUrl: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    title: String = "",
    showTitle: Boolean = true
) {
    // 翻转状态：控制封面正反面的显示
    var isFlipped by remember { mutableStateOf(false) }
    // Y轴旋转角度动画：0°(正面) ↔ 180°(背面)
    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "coverRotation"
    )

    // 阴影偏移动画：翻转时阴影减小，翻回时恢复正常
    val shadowOffset = remember { Animatable(0f) }
    LaunchedEffect(isFlipped) {
        shadowOffset.animateTo(
            targetValue = if (isFlipped) 0f else 8f,
            animationSpec = tween(300)
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer(
                rotationY = rotationY, // Y轴旋转
                cameraDistance = 12f * androidx.compose.ui.unit.Density(1f).density // 相机距离
            )
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(8.dp),
                clip = false
            )
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (onClick != null) {
                    // 可点击时：点击触反翻转和回调
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isFlipped = !isFlipped
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        // 根据旋转角度决定显示正面还是背面
        // 旋转角度 <= 90° 时显示正面封面图片
        if (rotationY <= 90f) {
            Image(
                painter = rememberAsyncImagePainter(imageUrl),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            // 旋转角度 > 90° 时显示背面（书名或提示文字）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.ifBlank { "点击查看详情" }, // 无书名时显示默认提示
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 倾斜卡片组件（Tilt Card）
 *
 * 用户在该卡片上拖拽手指时，卡片会跟随拖拽方向产生 3D 倾斜效果。
 * 松手后卡片平滑恢复到水平位置。最大倾斜角度由 [maxTilt] 控制。
 * 这种"跟随手指"的交互方式增强了卡片的物理感和趣味性。
 *
 * @param modifier 应用于容器的 Modifier
 * @param maxTilt 最大倾斜角度（度），默认 15°
 * @param content 卡片内容
 */
@Composable
fun TiltCard(
    modifier: Modifier = Modifier,
    maxTilt: Float = 15f,
    content: @Composable () -> Unit
) {
    // 当前的 X/Y 轴倾斜目标值
    var tiltX by remember { mutableStateOf(0f) }
    var tiltY by remember { mutableStateOf(0f) }

    // 使用动画平滑过渡倾斜值
    val animatedTiltX by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = tween(200),
        label = "tiltX"
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = tiltY,
        animationSpec = tween(200),
        label = "tiltY"
    )

    Box(
        modifier = modifier
            .graphicsLayer(
                rotationX = animatedTiltX, // 绕 X 轴旋转（上下倾斜）
                rotationY = animatedTiltY, // 绕 Y 轴旋转（左右倾斜）
                cameraDistance = 12f * androidx.compose.ui.unit.Density(1f).density
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        // 松手后重置倾斜为水平
                        tiltX = 0f
                        tiltY = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    // 拖拽方向映射为倾斜方向（Y 拖拽影响 X 旋转，X 拖拽影响 Y 旋转）
                    tiltX = (tiltX - dragAmount.y * 0.1f).coerceIn(-maxTilt, maxTilt)
                    tiltY = (tiltY + dragAmount.x * 0.1f).coerceIn(-maxTilt, maxTilt)
                }
            }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                clip = false
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

/**
 * 视差滚动卡片组件
 *
 * 根据滚动偏移量 [scrollOffset] 实现视差平移效果。
 * 滚动时卡片沿 Y 轴移动，同时略微缩放和减小阴影，
 * 营造出层次感和空间深度。常用于主页推荐卡片的视差布局。
 *
 * @param modifier 应用于容器的 Modifier
 * @param scrollOffset 当前滚动偏移量
 * @param parallaxFactor 视差因子，控制平移强度（默认 0.5）
 * @param content 卡片内容
 */
@Composable
fun ParallaxCard(
    modifier: Modifier = Modifier,
    scrollOffset: Float = 0f,
    parallaxFactor: Float = 0.5f,
    content: @Composable () -> Unit
) {
    // 计算视差平移量
    val parallaxOffset = scrollOffset * parallaxFactor

    Box(
        modifier = modifier
            .graphicsLayer(
                translationY = parallaxOffset, // Y轴视差平移
                scaleX = 1f - abs(parallaxOffset) * 0.0005f, // 缩放：远离时略微缩小
                scaleY = 1f - abs(parallaxOffset) * 0.0005f
            )
            .shadow(
                // 阴影高度随视差偏移递减，最低不小于 2dp
                elevation = (8f - abs(parallaxOffset) * 0.1f).coerceAtLeast(2f).dp,
                shape = RoundedCornerShape(16.dp),
                clip = false
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

/**
 * 堆叠封面组件
 *
 * 将多本书的封面以层叠方式展示，最多显示 [maxVisible] 本。
 * 底层封面会向右下方偏移，配合每层递增的阴影高度，营造真实的堆叠效果。
 *
 * @param imageUrls 封面图片 URL 列表
 * @param modifier 应用于容器的 Modifier
 * @param maxVisible 最多同时显示的封面数量，默认 3
 */
@Composable
fun StackedBookCovers(
    imageUrls: List<String>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3
) {
    // 只取前 maxVisible 张封面
    val visibleUrls = imageUrls.take(maxVisible)

    Box(modifier = modifier) {
        // 倒序渲染：后渲染的在上层（最上面的封面最后绘制）
        visibleUrls.reversed().forEachIndexed { index, url ->
            // 偏移量计算：底层的偏移更大
            val offset = (visibleUrls.size - 1 - index)
            Box(
                modifier = Modifier
                    .offset(x = (offset * 8).dp, y = (offset * 4).dp) // 逐步向右下偏移
                    .size(width = 80.dp, height = 120.dp) // 固定封面尺寸
                    .shadow(
                        elevation = (4 + offset * 2).dp, // 底层阴影递增
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Image(
                    painter = rememberAsyncImagePainter(url),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
