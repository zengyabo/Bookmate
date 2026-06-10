/**
 * FocusTimer.kt — BookMate 社交阅读平台
 *
 * 本文件实现阅读专注计时器（番茄钟风格）的 Overlay 组件。
 *
 * 功能概述：
 * - 默认 25 分钟倒计时，支持暂停/继续
 * - 计时进行中显示紧凑浮动卡片（顶部居中），读者可继续交互阅读界面
 * - 计时结束时弹出全屏对话框，展示成就感和操作选项（记录并退出 / 再来一轮）
 * - 使用脉冲动画让计时器视觉上更活跃
 * - 进度通过 CircularProgressIndicator 环形进度指示器直观显示
 *
 * 设计理念：不打断阅读流程——计时中浮动卡片仅占据顶部小面积，
 * 不阻止下层阅读界面的触摸交互。
 */
package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * 专注计时器 Overlay 组件
 *
 * 在阅读界面上层显示一个番茄钟风格的专注计时器。
 * 包含两种状态：
 * 1. 计时中：顶部浮动卡片，显示倒计时、进度环、暂停/关闭按钮
 * 2. 计时结束：全屏遮罩 + 中心对话框，显示成就和操作选项
 *
 * [isActive] 为 false 时组件不渲染任何内容。
 *
 * @param isActive 是否激活计时器（true 显示计时器，false 不渲染）
 * @param onDismiss 关闭计时器的回调
 * @param onSessionEnd 计时阶段结束时的回调，参数为已完成的分钟数
 * @param modifier 应用于根容器的 Modifier
 */
@Composable
fun FocusTimerOverlay(
    isActive: Boolean,
    onDismiss: () -> Unit,
    onSessionEnd: (minutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // 未激活时不渲染任何内容
    if (!isActive) return

    // 已流逝的秒数（计时器核心状态）
    var secondsElapsed by remember { mutableIntStateOf(0) }
    // 暂停状态
    var isPaused by remember { mutableStateOf(false) }
    // 计时是否已结束（到达目标时间）
    var showSessionEnd by remember { mutableStateOf(false) }
    // 目标专注时间：25 分钟（番茄钟标准时长）
    val targetMinutes = 25

    // 计时循环：每秒递增一次计时器
    LaunchedEffect(isPaused) {
        while (true) {
            delay(1000L) // 每秒执行一次
            if (!isPaused) {
                secondsElapsed++
                if (secondsElapsed >= targetMinutes * 60) {
                    // 到达目标时间，显示结束状态
                    showSessionEnd = true
                    return@LaunchedEffect
                }
            }
        }
    }

    // 计算剩余秒数、进度、分钟和秒
    val remainingSeconds = (targetMinutes * 60 - secondsElapsed).coerceAtLeast(0)
    val progress = secondsElapsed.toFloat() / (targetMinutes * 60) // 进度 0..1
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    // 脉冲动画：环形进度指示器的呼吸效果
    val pulse by rememberInfiniteTransition(label = "focusPulse").animateFloat(
        initialValue = 0.95f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "pulseA"
    )

    if (showSessionEnd) {
        // ── 计时结束状态：全屏模态对话框 ──
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xCC1A1814)) // 半透明深色遮罩
                .clickable(enabled = false) { }, // 阻止点击穿透
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282420)),
                modifier = Modifier.padding(40.dp)
            ) {
                Column(
                    Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 奖杯图标
                    Icon(
                        Icons.Outlined.EmojiEvents, null,
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(56.dp)
                    )
                    Text("专注完成！", color = Color.White,
                        fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("本次阅读 $targetMinutes 分钟",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                    Text("连续专注阅读是提升理解力的最佳方式",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp,
                        textAlign = TextAlign.Center)

                    // 操作按钮行
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 记录并退出按钮
                        OutlinedButton(
                            onClick = { onDismiss(); onSessionEnd(targetMinutes) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) { Text("记录并退出") }

                        // 再来一轮按钮
                        Button(
                            onClick = {
                                // 重置计时器并记录当前阶段
                                secondsElapsed = 0
                                showSessionEnd = false
                                onSessionEnd(targetMinutes)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC56A3C))
                        ) { Text("再来一轮") }
                    }
                }
            }
        }
    } else {
        // ── 计时中状态：顶部紧凑浮动卡片 ──
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Card(
                modifier = Modifier
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .width(220.dp), // 固定宽度，紧凑布局
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xE6282420) // 半透明深色背景
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 脉冲环形进度指示器
                    Box(
                        modifier = Modifier.size(36.dp).scale(pulse), // 脉冲缩放
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { progress }, // 当前进度
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFFC56A3C),
                            trackColor = Color.White.copy(alpha = 0.1f),
                            strokeWidth = 3.dp
                        )
                        // 环内显示剩余分钟数
                        Text(
                            "${minutes}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 倒计时显示（大号字体，MM:SS 格式）
                    Text(
                        String.format("%02d:%02d", minutes, seconds),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light
                    )

                    Spacer(Modifier.weight(1f))

                    // 暂停/继续按钮
                    IconButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // 关闭按钮（记录已完成分钟数后关闭）
                    IconButton(
                        onClick = {
                            onSessionEnd(secondsElapsed / 60)
                            onDismiss()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Close, null,
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
