/**
 * AnimatedComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含所有动画相关的 Composable 组件，涵盖：
 * - 视差滚动标题 (AnimatedTitle)
 * - 渐变文字 (GradientText)
 * - 打字机效果文字 (TypewriterText)
 * - 脉冲指示器 (PulseIndicator)
 * - 骨架屏加载动画 (ShimmerLoading)
 * - 科幻风格统计组件 (SciFiRevealCard, SciFiSectionHeader, SciFiStatValue)
 *
 * 这些组件用于增强 UI 的交互感和视觉吸引力，所有动画均使用 Compose 动画 API 实现。
 */
package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 视差滚动标题组件
 *
 * 根据滚动偏移量 [scrollOffset] 实现视差平移和缩放效果。
 * 滚动时文字向上平移并略微缩小，营造出层次感和深度。
 *
 * @param text 标题文字内容
 * @param modifier 应用于标题的 Modifier
 * @param fontSize 字体大小，默认 28sp
 * @param fontWeight 字体粗细，默认加粗
 * @param color 文字颜色，默认使用主题 onSurface 颜色
 * @param scrollOffset 当前滚动偏移量（像素），用于计算视差效果
 */
@Composable
fun AnimatedTitle(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 28.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    scrollOffset: Float = 0f
) {
    // 计算视差平移量：滚动偏移的 30%
    val parallaxOffset = scrollOffset * 0.3f
    // 计算缩放比例：从 1 到 0.8 之间，防止过度缩小
    val scale = (1f - (scrollOffset * 0.0005f)).coerceIn(0.8f, 1f)

    Text(
        text = text,
        modifier = modifier
            .graphicsLayer(
                translationY = parallaxOffset, // Y轴视差平移
                scaleX = scale,                // X轴缩放
                scaleY = scale                 // Y轴缩放
            ),
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        textAlign = TextAlign.Center
    )
}

/**
 * 渐变色文字组件
 *
 * 使用线性渐变颜色渲染文字，增强视觉冲击力。
 * [gradientColors] 参数接受颜色列表以兼容旧版调用方，实际只使用列表中的颜色生成渐变画刷。
 * 注意：当前实现为纯色，不使用渐变（仅使用第一个颜色）。
 *
 * @param text 文字内容
 * @param modifier 应用于文字的 Modifier
 * @param fontSize 字体大小，默认 24sp
 * @param fontWeight 字体粗细，默认加粗
 * @param gradientColors 渐变颜色列表，默认使用主题主色
 * @param fontStyle 字体样式（如斜体），可选
 * @param lineHeight 行高，可选
 */
@Composable
fun GradientText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    gradientColors: List<Color> = listOf(MaterialTheme.colorScheme.primary),
    fontStyle: FontStyle? = null,
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    // 通过线性渐变生成画刷
    val brush = Brush.linearGradient(gradientColors)
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        lineHeight = lineHeight,
        style = TextStyle(brush = brush) // 应用渐变画刷到文字样式
    )
}

/**
 * 打字机效果文字组件
 *
 * 模拟打字机逐字显示的效果。文字按字符逐个出现，每个字符之间有固定延迟。
 * 当 [text] 内容变化时，动画会重新开始。
 *
 * @param text 要显示的文字内容
 * @param modifier 应用于文字的 Modifier
 * @param fontSize 字体大小，默认 16sp
 * @param color 文字颜色，默认使用主题 onSurface 颜色
 * @param charDelay 每个字符之间的延迟时间（毫秒），默认 50ms
 */
@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    charDelay: Long = 50
) {
    // 记录当前已显示的字数
    var visibleChars by remember { mutableStateOf(0) }

    // 当文字变化时，重新执行打字机动画
    LaunchedEffect(text) {
        visibleChars = 0 // 重置显示进度
        text.forEachIndexed { index, _ ->
            kotlinx.coroutines.delay(charDelay) // 字符间延迟
            visibleChars = index + 1            // 逐个增加可见字数
        }
    }

    Text(
        text = text.take(visibleChars), // 只显示已完成动画的字符部分
        modifier = modifier,
        fontSize = fontSize,
        color = color
    )
}

/**
 * 脉冲指示器组件
 *
 * 用于显示实时状态（如在线/活跃状态）的动画圆点。
 * 同时进行缩放和透明度动画，产生呼吸/脉冲的视觉效果。
 *
 * @param modifier 应用于容器的 Modifier
 * @param color 脉冲指示器颜色，默认使用主题主色
 * @param size 指示器的基准尺寸，默认 12.dp
 */
@Composable
fun PulseIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 12.dp
) {
    // 创建无限循环的动画过渡
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    // 缩放动画：1x -> 1.5x 之间往复
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    // 透明度动画：0.8 -> 0.2 之间往复
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    // 外层容器，尺寸为指示器的两倍，确保缩放时不会裁剪
    Box(
        modifier = modifier.size(size * 2),
        contentAlignment = Alignment.Center
    ) {
        // 外层扩散光圈：使用缩放和透明度动画
        Canvas(
            modifier = Modifier.size(size * 2)
        ) {
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = size.toPx() * scale
            )
        }
        // 内层实心圆点：始终完全显示
        Canvas(
            modifier = Modifier.size(size)
        ) {
            drawCircle(color = color)
        }
    }
}

/**
 * 骨架屏闪烁加载动画组件
 *
 * 使用温暖的 surfaceVariant 色调（非通用灰色），通过线性渐变的位移动画实现闪烁效果。
 * 通常作为数据加载时的占位符使用。
 *
 * @param modifier 应用于容器的 Modifier
 * @param shape 骨架块的圆角形状，默认 8dp
 */
@Composable
fun ShimmerLoading(
    modifier: Modifier = Modifier,
    shape: androidx.compose.foundation.shape.RoundedCornerShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
) {
    // 基础颜色取主题的 surfaceVariant，保持与整体设计一致
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    // 闪烁颜色序列：亮 -> 暗 -> 亮，产生明暗交替的闪烁效果
    val shimmerColors = listOf(
        baseColor.copy(alpha = 0.8f),
        baseColor.copy(alpha = 0.3f),
        baseColor.copy(alpha = 0.8f)
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    // 渐变平移动画：控制亮斑在组件上的移动位置
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerTranslate"
    )

    // 使用线性渐变画刷，位置随动画偏移
    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim, translateAnim),
        end = Offset(translateAnim + 200f, translateAnim + 200f)
    )

    Box(
        modifier = modifier
            .background(brush, shape) // 应用闪烁渐变背景
    )
}

// ── 科幻风格统计组件 ──

/**
 * 科幻风格色彩常量对象
 *
 * 定义一系列青色调、紫色调和暗色调的颜色值，
 * 用于营造赛博朋克/科幻风格的数据展示界面。
 */
object SciFiColors {
    val Bg = Color(0xFF080C18)        // 深色背景
    val CardBg = Color(0xFF111827)     // 卡片背景色
    val Cyan = Color(0xFF00E5FF)       // 主青色调
    val CyanDim = Color(0xFF00838F)    // 暗青色
    val Purple = Color(0xFFB388FF)    // 紫色调
    val Green = Color(0xFF69F0AE)     // 绿色调
    val Border = Color(0xFF1E293B)    // 边框色
    val BorderGlow = Color(0xFF0D7377) // 边框发光色
    val Text = Color(0xFFE0E0E0)      // 正文文本色
    val TextDim = Color(0xFF64748B)   // 次要文本色
    val OverlayCyan = Color(0x1800E5FF) // 半透明青色覆盖层
}

/**
 * 科幻风格揭示卡片组件
 *
 * 数据可以处于加密隐藏状态，用户点击后解密显示真实内容。
 * 隐藏时显示扫描线动画、锁图标、"点击解密"提示和乱码效果。
 * 揭示后内容正常可见，并带有发光边框。
 *
 * @param revealed 当前是否已揭示
 * @param onReveal 点击揭示时的回调
 * @param modifier 应用于容器的 Modifier
 * @param label 隐藏状态下的标签文字，可为空
 * @param hiddenHint 隐藏状态下的提示文字，默认 "TAP TO DECRYPT"
 * @param content 揭示后显示的内容
 */
@Composable
fun SciFiRevealCard(
    revealed: Boolean,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    hiddenHint: String = "TAP TO DECRYPT",
    content: @Composable () -> Unit
) {
    // 发光边框透明度动画：揭示时为 0.6，隐藏时为 0.15
    val glowAlpha by animateFloatAsState(
        targetValue = if (revealed) 0.6f else 0.15f,
        animationSpec = tween(600),
        label = "glowAlpha"
    )

    // 扫描线动画：从顶部到底部循环移动
    val scanOffset by rememberInfiniteTransition(label = "scanLine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "scanY"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                // 绘制发光边框
                drawRoundRect(
                    color = SciFiColors.Cyan.copy(alpha = glowAlpha),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            .border(1.dp, SciFiColors.Border, RoundedCornerShape(14.dp)) // 普通边框
            .background(SciFiColors.CardBg) // 卡片背景
            .clickable { if (!revealed) onReveal() } // 未揭示时可点击
    ) {
        Box {
            content() // 先渲染实际内容

            // 如果未揭示，在内容上绘制遮盖层
            if (!revealed) {
                // 半透明遮罩层，覆盖内容
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SciFiColors.CardBg.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    // 扫描线效果
                    Canvas(Modifier.fillMaxSize()) {
                        val y = scanOffset * size.height // 当前扫描线Y位置
                        // 扫描线本身
                        drawLine(
                            color = SciFiColors.Cyan.copy(alpha = 0.3f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2f
                        )
                        // 扫描线下方的渐变辉光
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    SciFiColors.Cyan.copy(alpha = 0.08f),
                                    SciFiColors.Cyan.copy(alpha = 0f)
                                ),
                                startY = y,
                                endY = y + 80f
                            ),
                            topLeft = Offset(0f, y),
                            size = androidx.compose.ui.geometry.Size(size.width, 80f)
                        )
                    }

                    // 隐藏状态提示信息
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (label.isNotEmpty()) {
                            Text(
                                label,
                                color = SciFiColors.Cyan.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp
                            )
                        }
                        // 锁图标表示内容已加密
                        Icon(
                            Icons.Outlined.Lock,
                            null,
                            tint = SciFiColors.Cyan.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp)
                        )
                        // 点击提示
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.TouchApp,
                                null,
                                tint = SciFiColors.Cyan.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                hiddenHint,
                                color = SciFiColors.Cyan.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }
                        // 模拟加密乱码的文字效果
                        Text(
                            "▓▓▓▓ ▓▓▓▓▓▓ ▓▓▓▓",
                            color = SciFiColors.Cyan.copy(alpha = 0.2f),
                            fontSize = 10.sp,
                            letterSpacing = 3.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

/**
 * 科幻风格分区标题组件
 *
 * 在深色界面上显示带科技感装饰的元素。
 * 左侧有一个小型的圆形+虚线装饰图案，右侧是标题文字。
 *
 * @param title 标题文字
 * @param modifier 应用于容器的 Modifier
 * @param accentColor 主题色，默认 SciFiColors.Cyan
 */
@Composable
fun SciFiSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = SciFiColors.Cyan
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 绘制一个科技感装饰图标：半透明外圈 + 实心内圆 + 虚线
        Canvas(Modifier.size(14.dp)) {
            // 半透明外圈
            drawCircle(
                color = accentColor.copy(alpha = 0.3f),
                radius = size.minDimension / 2
            )
            // 实心内圆
            drawCircle(
                color = accentColor,
                radius = 3.dp.toPx()
            )
            // 水平虚线
            drawLine(
                color = accentColor.copy(alpha = 0.4f),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f))
            )
        }
        Text(
            title,
            color = accentColor.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
    }
}

/**
 * 科幻风格统计数值组件
 *
 * 显示一个加密/解密状态的数值，隐藏时显示 "---" 并降低透明度，
 * 揭示时以动画方式显示真实数值和单位。
 *
 * @param value 统计数值（揭示状态下显示）
 * @param revealed 是否已揭示
 * @param modifier 应用于容器的 Modifier
 * @param unit 数值单位（如 "分钟" "本"），可为空
 * @param accentColor 强调色，默认 SciFiColors.Cyan
 */
@Composable
fun SciFiStatValue(
    value: String,
    revealed: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    accentColor: Color = SciFiColors.Cyan
) {
    // 透明度动画：揭示后为 1（完全不透明），隐藏为 0.3
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.3f,
        animationSpec = tween(400),
        label = "valueAlpha"
    )

    Column(
        modifier = modifier.graphicsLayer(
            alpha = alpha // 应用透明度动画
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (revealed) value else "---", // 隐藏时显示破折号
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            letterSpacing = 1.sp
        )
        if (unit.isNotEmpty()) {
            Text(
                unit,
                fontSize = 11.sp,
                color = SciFiColors.TextDim,
                letterSpacing = 1.sp
            )
        }
    }
}
