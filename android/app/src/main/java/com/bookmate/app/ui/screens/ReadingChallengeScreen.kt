/**
 * 阅读挑战屏幕
 *
 * 该文件定义了 BookMate 应用中"阅读挑战"功能的所有 UI 组件。
 * 用户可以浏览和加入阅读挑战活动，查看挑战进度（当前/目标书本数）、
 * 参与人数和截止日期。已完成的挑战有特殊的视觉样式。
 * 主要组件包括：
 * - ReadingChallengeScreen: 挑战列表主屏幕
 * - ChallengeCard: 单个挑战卡片
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.ReadingChallengeDto
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.launch

/**
 * 阅读挑战主屏幕
 *
 * 以列表形式展示所有阅读挑战活动。用户可加入挑战，
 * 查看进度条和参与人数。右下角提供创建新挑战的浮动按钮。
 * 加入挑战后通过 Snackbar 提示结果并自动刷新列表。
 *
 * @param challenges 挑战数据列表
 * @param onBack 返回上一页的回调
 * @param onCreateChallenge 点击创建挑战按钮的回调
 * @param repository 数据仓库实例，用于加入挑战操作
 * @param userId 当前用户 ID，用于标识加入者身份
 * @param onRefresh 刷新挑战列表的回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingChallengeScreen(
    challenges: List<ReadingChallengeDto>,
    onBack: () -> Unit,
    onCreateChallenge: () -> Unit = {},
    repository: BookmateRepository? = null,
    userId: Long = 0L,
    onRefresh: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // 进入屏幕时自动加载数据
    LaunchedEffect(Unit) { onRefresh() }

    // Box 布局：主列表 + 浮动按钮 + Snackbar 叠加
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部导航栏
            TopAppBar(
                title = { Text("阅读挑战") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )

            if (challenges.isEmpty()) {
                // 空状态
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无挑战", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                // 挑战列表
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(challenges) { challenge ->
                        ChallengeCard(
                            challenge = challenge,
                            onJoin = {
                                // 加入挑战：调用 API，根据结果提示并刷新
                                scope.launch {
                                    val (dto, msg) = repository?.joinChallenge(challenge.id, userId) ?: Pair(null, "网络错误")
                                    if (dto != null) {
                                        snackbarHostState.showSnackbar("已加入「${challenge.title}」")
                                        onRefresh()
                                    } else {
                                        snackbarHostState.showSnackbar(msg ?: "加入失败")
                                    }
                                }
                            }
                        )
                    }
                    // 底部留白，避免被浮动按钮遮挡
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        // 右下角创建挑战浮动按钮
        FloatingActionButton(
            onClick = onCreateChallenge,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onPrimary)
        }

        // Snackbar 提示
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * 单个阅读挑战卡片
 *
 * 展示挑战标题、时间范围、描述、进度条、参与人数和加入状态。
 * 已完成的挑战使用 primaryContainer 背景色和绿色勾选图标。
 *
 * @param challenge 挑战数据
 * @param onJoin 点击"加入挑战"按钮的回调
 */
@Composable
fun ChallengeCard(challenge: ReadingChallengeDto, onJoin: () -> Unit = {}) {
    // 计算完成进度（0.0 ~ 1.0）
    val progress = if (challenge.targetBooks > 0)
        challenge.currentBooks.toFloat() / challenge.targetBooks else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            // 已完成挑战使用高亮背景色
            containerColor = if (challenge.completed) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // 头部行：图标 + 标题/时间 + 完成状态标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (challenge.completed) Icons.Outlined.CheckCircle else Icons.Outlined.Explore,
                    null,
                    tint = if (challenge.completed) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        challenge.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    // 挑战时间范围
                    Text(
                        "${challenge.startDate} — ${challenge.endDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 已完成标签
                if (challenge.completed) {
                    Text(
                        "已完成",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 挑战描述（可选）
            if (!challenge.description.isNullOrBlank()) {
                Text(
                    challenge.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
            }

            // 进度条区域：进度条 + 当前/目标数值
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) }, // 限制在 0-1 范围
                    modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (challenge.completed) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "${challenge.currentBooks} / ${challenge.targetBooks} 本",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(10.dp))

            // 底部行：参与人数 + 加入按钮/状态
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.People, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${challenge.participantCount} 人参与",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
                // 根据加入状态显示不同 UI
                if (challenge.joined) {
                    // 已加入：显示文字标签
                    Text(
                        "已加入",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                } else {
                    // 未加入：显示按键可点击加入
                    OutlinedButton(
                        onClick = onJoin,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("加入挑战", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
