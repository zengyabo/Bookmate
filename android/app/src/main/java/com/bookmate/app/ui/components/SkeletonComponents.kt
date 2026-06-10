/**
 * SkeletonComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含骨架屏（Skeleton Screen）占位组件，用于数据加载时显示
 * 页面内容的大致轮廓，减少用户等待时的感知空白。
 *
 * 包含以下组件：
 * - rememberShimmerBrush: 生成闪烁渐变画刷（暖白调，与 App 设计色调一致）
 * - SkeletonBox: 通用矩形骨架块
 * - SkeletonCircle: 圆形骨架块（用于头像等）
 * - SkeletonBookCard: 书本卡片骨架（封面矩形 + 标题 + 作者行）
 * - SkeletonPostCard: 帖子卡片骨架（头像圆 + 名称 + 正文行）
 * - SkeletonHomeGrid: 首页网格骨架（两个分类区，每区 3 本书）
 * - SkeletonShelfGrid: 书架网格骨架（3 列 2 行的封面网格）
 *
 * 所有骨架屏使用统一的闪烁动画（1.2 秒无限循环），
 * 颜色采用暖米白色调（#E8E5DE / #F5F3ED），而非通用灰色，
 * 以匹配 BookMate 温暖文学风的整体设计调性。
 */
package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 生成闪烁渐变画刷
 *
 * 使用 Compose 的无限过渡动画生成一个水平移动的线性渐变画刷。
 * 渐变色使用暖米白色调（而非通用灰色），与 BookMate 的温暖文学风设计保持一致。
 *
 * 动画参数：
 * - 循环时长 1200ms
 * - 线性缓动（LinearEasing），匀速移动
 * - 循环模式：Restart（每次从头开始，避免反向移动）
 *
 * @return 用于骨架屏背景的 Brush 画刷
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    // 水平平移动画：控制渐变亮斑的位置
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    // 返回线性渐变画刷：暖白 -> 亮暖白 -> 暖白
    return Brush.linearGradient(
        colors = listOf(
            androidx.compose.ui.graphics.Color(0xFFE8E5DE), // 暖米白（暗）
            androidx.compose.ui.graphics.Color(0xFFF5F3ED), // 暖米白（亮）
            androidx.compose.ui.graphics.Color(0xFFE8E5DE)  // 暖米白（暗）
        ),
        // 渐变起点和终点随动画平移，产生"光带扫过"效果
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim, 0f)
    )
}

/**
 * 通用矩形骨架块
 *
 * 一个指定宽高的矩形占位块，带有闪烁动画效果。
 * 适用于标题、副标题、段落、按钮等文本区域的数据加载占位。
 *
 * @param width 骨架块宽度
 * @param height 骨架块高度
 * @param modifier 应用于骨架块的 Modifier
 * @param radius 圆角大小，默认 8dp
 */
@Composable
fun SkeletonBox(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp
) {
    Box(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius)) // 圆角裁剪
            .background(rememberShimmerBrush()) // 闪烁背景
    )
}

/**
 * 圆形骨架块
 *
 * 用于头像、图标等圆形元素的占位。带闪烁动画。
 *
 * @param size 圆形骨架的直径
 * @param modifier 应用于骨架的 Modifier
 */
@Composable
fun SkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape) // 圆形裁剪
            .background(rememberShimmerBrush()) // 闪烁背景
    )
}

/**
 * 书本卡片骨架屏
 *
 * 模拟书本卡片的加载占位，包含：
 * - 封面矩形（140x200dp）
 * - 书名字行（120dp 宽）
 * - 作者行（80dp 宽）
 *
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun SkeletonBookCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(140.dp)) {
        SkeletonBox(width = 140.dp, height = 200.dp, radius = 10.dp) // 封面占位
        Spacer(Modifier.height(10.dp))
        SkeletonBox(width = 120.dp, height = 14.dp, radius = 4.dp) // 书名占位
        Spacer(Modifier.height(6.dp))
        SkeletonBox(width = 80.dp, height = 12.dp, radius = 4.dp) // 作者占位
    }
}

/**
 * 帖子/动态卡片骨架屏
 *
 * 模拟社区动态卡片的加载占位，包含：
 * - 头像圆（40dp）
 * - 用户名行（100dp）
 * - 日期行（60dp，较短）
 * - 正文第一行（全宽）
 * - 正文第二行（70% 宽度）
 *
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun SkeletonPostCard(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        // 头部：头像 + 用户名/日期
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            SkeletonCircle(40.dp) // 头像占位
            Spacer(Modifier.width(12.dp))
            Column {
                SkeletonBox(width = 100.dp, height = 14.dp, radius = 4.dp) // 用户名
                Spacer(Modifier.height(4.dp))
                SkeletonBox(width = 60.dp, height = 10.dp, radius = 4.dp) // 日期
            }
        }
        Spacer(Modifier.height(10.dp))
        // 正文第一行（全宽）
        SkeletonBox(width = Dp.Unspecified, height = 14.dp, radius = 4.dp, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        // 正文第二行（70% 宽，模拟未填满行）
        SkeletonBox(width = Dp.Unspecified, height = 14.dp, radius = 4.dp, modifier = Modifier.fillMaxWidth(0.7f))
    }
}

/**
 * 首页网格骨架屏
 *
 * 模拟首页的书籍推荐网格布局，包含两个分类区：
 * - 分类标题骨架（140dp 宽）
 * - 3 本书的横向排列（每本使用 SkeletonBookCard）
 * - 两组分类区之间 24dp 间距
 *
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun SkeletonHomeGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        // 第一分类标题
        SkeletonBox(width = 140.dp, height = 22.dp, radius = 4.dp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(12.dp))
        // 第一分类书籍行
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBookCard() } // 3 本书
        }
        Spacer(Modifier.height(24.dp))
        // 第二分类标题
        SkeletonBox(width = 140.dp, height = 22.dp, radius = 4.dp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(12.dp))
        // 第二分类书籍行
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBookCard() } // 3 本书
        }
    }
}

/**
 * 书架网格骨架屏
 *
 * 模拟书架页面的 3 列网格布局，包含 2 行 x 3 列的封面占位块。
 * 每个封面占位块尺寸约 110x160dp（按权重自适应）。
 *
 * @param modifier 应用于容器的 Modifier
 */
@Composable
fun SkeletonShelfGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        // 第一行：3 个封面
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBox(width = 110.dp, height = 160.dp, radius = 10.dp, modifier = Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(16.dp))
        // 第二行：3 个封面
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBox(width = 110.dp, height = 160.dp, radius = 10.dp, modifier = Modifier.weight(1f)) }
        }
    }
}
