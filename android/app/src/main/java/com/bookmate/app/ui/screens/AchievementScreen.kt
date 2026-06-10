/**
 * 阅读成就屏幕
 *
 * 该文件定义了 BookMate 应用中"阅读成就"功能的所有 UI 组件。
 * 用户可以查看自己已解锁和未解锁的成就，了解每个成就的达成条件，
 * 并分享已解锁的成就到其他应用。
 * 主要组件包括：
 * - AchievementScreen: 成就列表主屏幕
 * - AchievementCard: 单个成就卡片
 * - getAchievementIcon: 根据成就类别获取对应图标的工具函数
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.AchievementDto
import com.bookmate.app.ui.components.AchievementShareCard

/**
 * 成就展示主屏幕
 *
 * 顶部显示成就总数和解锁进度条，下方以列表形式展示所有成就。
 * 已解锁的成就可通过分享按钮分享到社交平台。
 *
 * @param achievements 成就数据列表，包含解锁状态和达成条件
 * @param onBack 返回上一页的回调
 * @param totalBooks 用户总共阅读的书籍数，用于分享文案
 * @param totalMinutes 用户总阅读时长（分钟），用于分享文案
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementScreen(
    achievements: List<AchievementDto>,
    onBack: () -> Unit,
    totalBooks: Int = 0,
    totalMinutes: Long = 0
) {
    // 当前选中要分享的成就（非 null 时弹出分享对话框）
    var shareAchievement by remember { mutableStateOf<AchievementDto?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("阅读成就") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (achievements.isEmpty()) {
            // 加载中状态
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("加载中...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            val unlocked = achievements.count { it.unlocked }
            val total = achievements.size

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 顶部进度概览卡片
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 奖杯图标
                            Icon(
                                Icons.Outlined.EmojiEvents, null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                // 已解锁 / 总数
                                Text(
                                    "已达成 $unlocked / $total 项成就",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                // 进度条：已解锁数 / 总数
                                LinearProgressIndicator(
                                    progress = { if (total > 0) unlocked.toFloat() / total else 0f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }

                // 成就列表
                items(achievements) { achievement ->
                    AchievementCard(
                        achievement = achievement,
                        // 仅已解锁成就支持分享
                        onShare = if (achievement.unlocked) {{ shareAchievement = achievement }} else null
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // 分享成就对话框：显示可分享的成就卡片和分享/取消按钮
    if (shareAchievement != null) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val ach = shareAchievement ?: return
        AlertDialog(
            onDismissRequest = { shareAchievement = null },
            title = { Text("分享成就") },
            text = {
                // 成就分享卡片：垂直可滚动，展示成就详情
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    AchievementShareCard(
                        achievementName = ach.name,
                        achievementDesc = ach.description,
                        categoryIcon = ach.category,
                        unlockedDate = ach.unlockedAt?.take(10) ?: "",
                        totalBooks = totalBooks,
                        totalMinutes = totalMinutes
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    // 构建分享文案，包含成就信息、阅读数据和 App 链接
                    val shareText = "我在 Bookmate 解锁了成就「${ach.name}」！${ach.description}\n\n已读 ${totalBooks} 本书，阅读 ${totalMinutes/60}h${totalMinutes%60}m。\n以书会友，来找我一起读书吧！\nhttp://[REDACTED-SERVER-IP]:8080/"
                    // 通过 Android 系统分享 Intent 发送
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(android.content.Intent.createChooser(intent, "分享成就"))
                    shareAchievement = null
                }) { Text("分享") }
            },
            dismissButton = {
                TextButton(onClick = { shareAchievement = null }) { Text("取消") }
            }
        )
    }
}

/**
 * 单个成就卡片组件
 *
 * 展示成就图标（圆形背景）、名称、描述、达标条件和解锁状态。
 * 已解锁的成就显示解锁日期和分享按钮。
 *
 * @param achievement 成就数据
 * @param onShare 点击分享按钮的回调，为 null 时表示不可分享（未解锁）
 */
@Composable
fun AchievementCard(achievement: AchievementDto, onShare: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧：成就图标，圆形背景，颜色根据解锁状态变化
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (achievement.unlocked) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant // 未解锁为灰色
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    getAchievementIcon(achievement.category),
                    null,
                    tint = if (achievement.unlocked) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            // 中间：成就名称、描述、目标数值
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    achievement.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (achievement.unlocked) MaterialTheme.colorScheme.onSurface
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // 显示达标阈值和单位（如"目标: 10本"）
                if (achievement.thresholdValue > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "目标: ${achievement.thresholdValue}${achievement.thresholdUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            // 右侧：解锁日期 + 分享按钮（仅已解锁时显示）
            if (achievement.unlocked && achievement.unlockedAt != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        achievement.unlockedAt.take(10), // 显示日期部分
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (onShare != null) {
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 根据成就类别返回对应的 Material 图标
 *
 * 不同类别使用不同的视觉隐喻：
 * - "入门" -> 旗帜（起点）
 * - "阅读" -> 书本（阅读量）
 * - "互动" -> 编辑（参与度）
 * - "社交" -> 人物（社交）
 * - "毅力" -> 火焰（坚持）
 * - "探索" -> 探索（发现）
 * - 其他 -> 星形（默认）
 *
 * @param category 成就类别中文名称
 * @return 对应的 Icon 实例
 */
private fun getAchievementIcon(category: String) = when (category) {
    "入门" -> Icons.Outlined.Flag
    "阅读" -> Icons.Outlined.AutoStories
    "互动" -> Icons.Outlined.Edit
    "社交" -> Icons.Outlined.People
    "毅力" -> Icons.Outlined.LocalFireDepartment
    "探索" -> Icons.Outlined.Explore
    else -> Icons.Outlined.Star
}
