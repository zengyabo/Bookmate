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

data class OnboardingPage(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val subtitle: String
)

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

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Spacer(Modifier.weight(1f))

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

                GradientText(
                    text = data.title,
                    fontSize = 32.sp,
                    gradientColors = AppGradients.Primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(16.dp))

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

        // Page indicators
        Row(
            Modifier.padding(vertical = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(onboardingPages.size) { idx ->
                val isSelected = pagerState.currentPage == idx
                val color by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary
                                 else MaterialTheme.colorScheme.outlineVariant,
                    animationSpec = tween(300),
                    label = "dot$idx"
                )
                Box(
                    Modifier
                        .size(if (isSelected) 24.dp else 8.dp, 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        GradientButton(
            onClick = onGetStarted,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = listOf(MaterialTheme.colorScheme.primary)
        ) {
            Text(
                if (pagerState.currentPage == onboardingPages.lastIndex) "开始使用" else "继续",
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        if (pagerState.currentPage < onboardingPages.lastIndex) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onGetStarted) {
                Text("跳过", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(Modifier.weight(0.5f))
    }
}
