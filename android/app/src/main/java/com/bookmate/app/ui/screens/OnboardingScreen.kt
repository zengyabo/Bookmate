/**
 * 应用启动引导屏幕
 *
 * 该文件定义了 BookMate 应用首次启动时的引导页 UI 组件。
 * 通过 3 页可滑动的 HorizontalPager 展示应用核心功能卖点，
 * 包含动画圆点指示器、"继续/开始使用"按钮和"跳过"选项。
 *
 * 主要组件包括：
 * - OnboardingPage: 引导页的 UI 数据模型
 * - OnboardingScreen: 引导页主屏幕
 */
package com.bookmate.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.ui.components.GradientText
import com.bookmate.app.ui.components.GradientButton
import com.bookmate.app.ui.theme.AppGradients

/**
 * 引导页的 UI 数据模型
 *
 * @param icon 页面展示的图标（Material Design 图标）
 * @param title 页面标题文字
 * @param subtitle 页面副标题/描述文字
 */
data class OnboardingPage(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String
)

/**
 * 预设的 3 张引导页内容
 *
 * 页面 1: 以书会友 —— 社交阅读理念
 * 页面 2: AI 阅读伙伴 —— 智能推荐与对话
 * 页面 3: 共读社区 —— 社区互动与思想碰撞
 */
private val onboardingPages = listOf(
    OnboardingPage(
        icon = Icons.AutoMirrored.Outlined.MenuBook,
        title = "以书会友",
        subtitle = "在阅读中遇见共鸣的灵魂\n每一本书都是一次相遇"
    ),
    OnboardingPage(
        icon = Icons.Outlined.AutoAwesome,
        title = "AI 阅读伙伴",
        subtitle = "智能推荐、深度书评、实时对话\n让 AI 成为你的专属读书向导"
    ),
    OnboardingPage(
        icon = Icons.Outlined.Groups,
        title = "共读社区",
        subtitle = "发现书友、分享见解、碰撞思想\n阅读不再是一个人的旅程"
    )
)

/**
 * 引导页主屏幕
 *
 * 使用 HorizontalPager 实现横向滑动的多页引导。
 * 包含动画圆点指示器（选中时圆点变长），按钮文字随页面切换
 * 在"继续"和"开始使用"之间变化，最后一页前都提供"跳过"按钮。
 *
 * @param onGetStarted 点击"开始使用"或"跳过"时的回调
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit
) {
    // HorizontalPager 的状态管理，控制当前显示的引导页索引
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 顶部弹性空间，将内容推向视觉中心
        Spacer(Modifier.weight(1f))

        // 水平滑动引导页面
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(3f)
        ) { page ->
            val data = onboardingPages[page]
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // 图标圆形背景：主色容器色 + 主色图标
                Box(
                    Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        data.icon,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(Modifier.height(40.dp))

                // 标题：使用渐变色文字（GradientText 组件）
                GradientText(
                    text = data.title,
                    fontSize = 32.sp,
                    gradientColors = AppGradients.Primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

                // 副标题：灰色斜体，居中显示
                Text(
                    data.subtitle,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 26.sp,
                    fontFamily = FontFamily.Default,
                    fontStyle = FontStyle.Italic
                )
            }
        }

        // 页面指示器：动画圆点
        Row(
            Modifier.padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(onboardingPages.size) { idx ->
                val isSelected = pagerState.currentPage == idx
                // 圆点颜色动画：选中为主色，未选中为 outlineVariant
                val color by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                 else MaterialTheme.colorScheme.outlineVariant,
                    animationSpec = tween(300),  // 300ms 过渡动画
                    label = "dot$idx"
                )
                // 选中圆点为长条状（24x8dp），未选中为小圆（8x8dp）
                Box(
                    Modifier
                        .size(if (isSelected) 24.dp else 8.dp, 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 主要操作按钮：渐变按钮
        GradientButton(
            onClick = onGetStarted,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = listOf(MaterialTheme.colorScheme.primary)
        ) {
            Text(
                // 最后一页显示"开始使用"，其他页显示"继续"
                if (pagerState.currentPage == onboardingPages.lastIndex) "开始使用" else "继续",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 非最后一页时显示"跳过"按钮，允许用户直接进入应用
        if (pagerState.currentPage < onboardingPages.lastIndex) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onGetStarted) {
                Text("跳过", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 底部弹性空间，保持视觉平衡
        Spacer(Modifier.weight(0.5f))
    }
}
