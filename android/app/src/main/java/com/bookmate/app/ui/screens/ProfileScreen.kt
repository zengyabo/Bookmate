package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.components.CardElevation
import com.bookmate.app.ui.theme.AppGradients

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    onMyPosts: () -> Unit,
    onMyFavorites: () -> Unit,
    onMyHistory: () -> Unit,
    onBookmarksNotes: () -> Unit = {},
    onOfflineDownloads: () -> Unit = {},
    onChangeFontSize: () -> Unit,
    onClearCache: () -> Unit,
    onEditProfile: () -> Unit = {},
    onStatClick: (String) -> Unit = {},
    onViewAllRecommendations: () -> Unit = {},
    isDarkMode: Boolean = false,
    onDarkModeChanged: ((Boolean) -> Unit)? = null,
    onNotifications: () -> Unit = {},
    notificationCount: Long = 0,
    onAchievements: () -> Unit = {},
    onLeaderboard: () -> Unit = {},
    onBookGroups: () -> Unit = {},
    onReadingChallenge: () -> Unit = {},
    onChangePassword: () -> Unit = {},
    onAdmin: () -> Unit = {},
    onFollowing: () -> Unit = {},
    onMessages: () -> Unit = {},
    messageUnread: Long = 0,
    isAdmin: Boolean = false,
    onShelfSummary: () -> Unit = {},
    cacheSize: String = "计算中...",
    userId: Long = 0L,
    username: String = "书友",
    bio: String = "连系每一段阅读时光",
    avatarUrl: String? = null,
    tags: List<String> = emptyList(),
    totalHours: Int = 0,
    totalBooks: Int = 0,
    totalWords: Long = 0,
    badges: List<com.bookmate.app.data.model.AchievementDto> = emptyList(),
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        TopBrand(
            title = "Bookmate",
            notificationCount = notificationCount,
            onNotifications = onNotifications
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

        ModernCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardElevation.Medium
        ) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Box(
                        Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = "头像",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(46.dp))
                        }
                    }
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onEditProfile() }
                            .background(MaterialTheme.colorScheme.primary)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Text(username, fontFamily = FontFamily.Default, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                    if (userId > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Tag, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                            Text("ID: $userId", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                    Text(
                        bio,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp,
                        fontSize = 13.sp,
                        maxLines = 2
                    )
                    if (tags.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            tags.forEach { tag ->
                                AssistChip(onClick = {}, label = { Text(tag) })
                            }
                        }
                    }
                }
            }
        }

        // Stats card — rich, premium feel
        ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Medium) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RichStat(Icons.Outlined.Schedule, "${totalHours}", "小时", "阅读时长", onClick = { onStatClick("阅读时间") })
                Box(Modifier.width(1.dp).height(48.dp).background(MaterialTheme.colorScheme.outlineVariant))
                RichStat(Icons.Outlined.AutoStories, "$totalBooks", "本", "阅读数量", onClick = { onStatClick("阅读书籍") })
                Box(Modifier.width(1.dp).height(48.dp).background(MaterialTheme.colorScheme.outlineVariant))
                RichStat(Icons.AutoMirrored.Outlined.MenuBook, formatWords(totalWords), "字", "累计字数", onClick = { onStatClick("字数") })
            }
        }

        // Section header with accent line
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("精选推荐", style = MaterialTheme.typography.headlineMedium)
                Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
            }
            Text(
                "查看全部",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clickable { onViewAllRecommendations() }
            )
        }

        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val unlockedBadges = badges.filter { it.unlocked }
            if (unlockedBadges.isEmpty()) {
                BadgeItem("开始阅读", Icons.Outlined.AutoStories, MaterialTheme.colorScheme.primary)
            } else {
                unlockedBadges.forEach { achievement ->
                    val icon = when (achievement.category) {
                        "入门" -> Icons.Outlined.Flag
                        "阅读" -> Icons.Outlined.AutoStories
                        "互动" -> Icons.Outlined.Edit
                        "社交" -> Icons.Outlined.People
                        "毅力" -> Icons.Outlined.LocalFireDepartment
                        "探索" -> Icons.Outlined.Explore
                        else -> Icons.Outlined.Star
                    }
                    BadgeItem(achievement.name, icon, MaterialTheme.colorScheme.primary, iconTint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        MenuCard("我的帖子", Icons.Outlined.DynamicFeed, onClick = onMyPosts)
        MenuCard("我的收藏", Icons.Outlined.Favorite, onClick = onMyFavorites)
        MenuCard("关注与粉丝", Icons.Outlined.People, onClick = onFollowing)
        MenuCard("消息", Icons.AutoMirrored.Outlined.Chat, rightText = if (messageUnread > 0) "${messageUnread}条未读" else null, onClick = onMessages)
        MenuCard("阅读历史", Icons.Outlined.HistoryEdu, onClick = onMyHistory)
        MenuCard("书签笔记", Icons.Outlined.Bookmark, onClick = onBookmarksNotes)
        MenuCard("离线下载", Icons.Outlined.Download, rightText = "管理", onClick = onOfflineDownloads)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("系统设置", style = MaterialTheme.typography.headlineMedium)
            Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.secondary))
        }

        MenuCard("阅读成就", Icons.Outlined.EmojiEvents, rightText = "查看", onClick = onAchievements)
        MenuCard("阅读排行榜", Icons.Outlined.Leaderboard, rightText = "查看", onClick = onLeaderboard)
        if (isAdmin) {
            MenuCard("管理后台", Icons.Outlined.AdminPanelSettings, rightText = "进入", onClick = onAdmin)
        }
        MenuCard("读书小组", Icons.Outlined.Groups, rightText = "加入", onClick = onBookGroups)
        MenuCard("阅读挑战", Icons.Outlined.Flag, rightText = "参与", onClick = onReadingChallenge)

        ModernCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardElevation.Small
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.DarkMode, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("夜间模式", modifier = Modifier.weight(1f))
                Switch(checked = isDarkMode, onCheckedChange = { onDarkModeChanged?.invoke(it) })
            }
        }

        MenuCard("修改密码", Icons.Outlined.Lock, rightText = "安全", onClick = onChangePassword)
        MenuCard("AI 阅读报告", Icons.Outlined.AutoAwesome, rightText = "生成", onClick = onShelfSummary)
        MenuCard("字体设置", Icons.Outlined.FormatSize, rightText = "调整", onClick = onChangeFontSize)
        MenuCard("清理缓存", Icons.Outlined.DeleteSweep, rightText = cacheSize, onClick = onClearCache)

        GradientButton(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
            enabled = true
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("退出登录", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(Modifier.height(12.dp))
        }
    }

}

@Composable
private fun StatItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RichStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    unit: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(2.dp))
            Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
        }
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

@Composable
private fun BadgeItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    iconTint: Color = MaterialTheme.colorScheme.onPrimary
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(86.dp)) {
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = iconTint, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 15.sp)
    }
}

@Composable
private fun MenuCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    rightText: String? = null,
    onClick: (() -> Unit)? = null
) {
    ModernCard(
        modifier = Modifier
            .fillMaxWidth(),
        elevation = CardElevation.Small,
        onClick = onClick
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(title, modifier = Modifier.weight(1f))
            if (rightText != null) {
                Text(rightText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun formatWords(n: Long): String {
    return when {
        n >= 1000000 -> "${n / 1000000}.${(n % 1000000) / 100000}M"
        n >= 1000 -> "${n / 1000}.${(n % 1000) / 100}K"
        else -> n.toString()
    }
}
