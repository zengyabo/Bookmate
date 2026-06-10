/**
 * 阅读排行榜屏幕
 *
 * 该文件定义了 BookMate 应用中"阅读排行榜"功能的所有 UI 组件。
 * 用户可以按综合、阅读时长、读书数量等维度查看排名。
 * 前 3 名有特殊的视觉高亮效果，用奖杯图标代替数字。
 * 主要组件包括：
 * - LeaderboardScreen: 排行榜主屏幕
 * - LeaderboardCard: 单个排名条目卡片
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.bookmate.app.data.model.LeaderboardEntryDto

/**
 * 阅读排行榜主屏幕
 *
 * 展示按阅读数据排名的用户列表。顶部提供筛选芯片，支持：
 * - 综合：综合排名
 * - 阅读时长：按总阅读分钟数排名
 * - 读书数量：按已读书籍数排名
 *
 * @param entries 排行榜条目列表，已按选定维度排序
 * @param onBack 返回上一页的回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntryDto>,
    onBack: () -> Unit
) {
    // 当前选中的排行类型：composite/综合, minutes/阅读时长, books/读书数量
    var selectedType by remember { mutableStateOf("composite") }

    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("阅读排行榜") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 排行类型筛选芯片行
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("composite" to "综合", "minutes" to "阅读时长", "books" to "读书数量").forEach { (type, label) ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(label) }
                )
            }
        }

        if (entries.isEmpty()) {
            // 空状态
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无排行数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            // 排行榜列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(entries) { index, entry ->
                    LeaderboardCard(
                        entry = entry,
                        isTop3 = index < 3 // 前 3 名有视觉高亮
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

/**
 * 排行榜单个条目卡片
 *
 * 展示用户排名、头像/图标、用户名、阅读数据和积分。
 * 前 3 名使用奖杯图标 + 彩色圆形背景，其余显示数字排名 + 灰色背景。
 *
 * @param entry 排名条目数据，包含用户名、阅读数、积分等
 * @param isTop3 是否为前三名，控制高亮样式
 */
@Composable
fun LeaderboardCard(entry: LeaderboardEntryDto, isTop3: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            // 前三名使用 primaryContainer 背景色突出显示
            containerColor = if (isTop3) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 排名徽章：圆形背景 + 奖杯图标（前三）或数字（其他）
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(
                    when (entry.rank) {
                        1 -> MaterialTheme.colorScheme.primary     // 第1名：主色
                        2 -> MaterialTheme.colorScheme.secondary   // 第2名：次要色
                        3 -> MaterialTheme.colorScheme.tertiary    // 第3名：第三色
                        else -> MaterialTheme.colorScheme.surfaceVariant // 其余：灰色
                    }
                ),
                contentAlignment = Alignment.Center
            ) {
                if (entry.rank <= 3) {
                    // 前3名显示奖杯图标
                    Icon(
                        Icons.Outlined.EmojiEvents, null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    // 其余显示排名数字
                    Text(
                        "${entry.rank}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            // 用户信息：用户名 + 阅读数据
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.username,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "${entry.booksRead} 本书",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${entry.minutesRead} 分钟",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 积分信息：大字号显示积分数值
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${entry.score}",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "积分",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
