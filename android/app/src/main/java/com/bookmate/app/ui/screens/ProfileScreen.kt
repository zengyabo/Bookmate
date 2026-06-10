/**
 * ProfileScreen.kt — BookMate 个人中心页面
 *
 * 本文件实现了用户个人中心的全部 UI，是用户查看个人信息、管理设置
 * 和访问各项功能的总入口。整合了数据展示、快捷操作和系统设置。
 *
 * 页面结构（从上到下）：
 * 1. 顶部品牌栏（含通知入口）
 * 2. 用户信息卡（头像、用户名、ID、简介、标签）
 * 3. 阅读统计卡（时长、数量、字数）
 * 4. 精选推荐（徽章/成就展示）
 * 5. 功能菜单区（我的帖子、收藏、关注、消息等）
 * 6. 系统设置区（成就、排行榜、夜间模式、密码、字体等）
 * 7. 退出登录按钮
 *
 * 设计理念：
 * - 采用"卡片式"布局，通过 ModernCard 实现统一的视觉风格
 * - 统计数据使用 RichStat 组件，大号数字 + 单位 + 副标题的层次结构
 * - 菜单项使用统一的 MenuCard 组件，图标 + 标题 + 右箭头/附加文本
 * - 夜间模式开关直接集成在页面中，无需进入子页面
 * - 头像支持在线 URL 加载和本地默认图标兜底
 */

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

/**
 * 个人中心页面主组件
 *
 * 渲染用户的个人资料、阅读统计、成就徽章、功能菜单和系统设置。
 * 是用户查看个人信息和管理各项功能的入口页。
 *
 * @param onLogout                 退出登录的回调
 * @param onMyPosts                查看我的帖子的回调
 * @param onMyFavorites            查看我的收藏的回调
 * @param onMyHistory              查看阅读历史的回调
 * @param onBookmarksNotes         查看书签笔记的回调
 * @param onOfflineDownloads       查看离线下载的回调
 * @param onChangeFontSize         调整字体大小的回调
 * @param onClearCache             清理缓存的回调
 * @param onEditProfile            编辑个人资料的回调
 * @param onStatClick              点击统计数据项的回调，传入统计类型名称
 * @param onViewAllRecommendations 查看全部推荐的回调
 * @param isDarkMode               当前是否为夜间模式
 * @param onDarkModeChanged        夜间模式切换的回调，传入新状态
 * @param onNotifications          打开通知页面的回调
 * @param notificationCount        未读通知数量
 * @param onAchievements           查看阅读成就的回调
 * @param onLeaderboard            查看排行榜的回调
 * @param onBookGroups             查看读书小组的回调
 * @param onReadingChallenge       查看阅读挑战的回调
 * @param onChangePassword         修改密码的回调
 * @param onAdmin                  进入管理后台的回调（仅管理员可见）
 * @param onFollowing              查看关注与粉丝的回调
 * @param onMessages               查看消息的回调
 * @param messageUnread            未读消息数量
 * @param isAdmin                  当前用户是否为管理员
 * @param onShelfSummary           生成 AI 阅读报告的回调
 * @param cacheSize                缓存大小文本（如 "12.3 MB"）
 * @param userId                   当前用户 ID
 * @param username                 用户昵称
 * @param bio                      用户个人简介
 * @param avatarUrl                用户头像 URL（可选）
 * @param tags                     用户兴趣标签列表
 * @param totalHours               累计阅读小时数
 * @param totalBooks                累计阅读书籍数量
 * @param totalWords               累计阅读字数
 * @param badges                   已有成就徽章列表
 * @param modifier                 可选的 Modifier
 */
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
        // ── 顶部品牌栏：Bookmate 标识 + 通知按钮 ──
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

        // ── 用户信息卡 ──
        // 包含头像（可点击编辑）、用户名、ID、简介和兴趣标签
        ModernCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardElevation.Medium
        ) {
            Row(
                Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 头像区域：图片/默认图标 + 右下角编辑按钮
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
                    // 右下角编辑按钮：主色圆形背景 + 白色编辑图标 + 表面色边框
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

                // 右侧信息列：用户名 + ID + 简介 + 标签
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
                        maxLines = 2  // 简介最多显示 2 行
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

        // ── 阅读统计卡 ──
        // 三列等分布局：阅读时长 / 阅读数量 / 累计字数
        // 使用竖线分隔符增强数据层次感
        ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Medium) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RichStat(Icons.Outlined.Schedule, "${totalHours}", "小时", "阅读时长", onClick = { onStatClick("阅读时间") })
                Box(Modifier.width(1.dp).height(48.dp).background(MaterialTheme.colorScheme.outlineVariant))  // 分隔线
                RichStat(Icons.Outlined.AutoStories, "$totalBooks", "本", "阅读数量", onClick = { onStatClick("阅读书籍") })
                Box(Modifier.width(1.dp).height(48.dp).background(MaterialTheme.colorScheme.outlineVariant))
                RichStat(Icons.AutoMirrored.Outlined.MenuBook, formatWords(totalWords), "字", "累计字数", onClick = { onStatClick("字数") })
            }
        }

        // ── 精选推荐区块标题 ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("精选推荐", style = MaterialTheme.typography.headlineMedium)
                // 主色装饰下划线
                Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
            }
            Text(
                "查看全部",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clickable { onViewAllRecommendations() }
            )
        }

        // ── 成就徽章横向滚动展示 ──
        // 根据成就分类映射不同图标，未解锁时显示默认引导徽章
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

        // ── 功能菜单区 ──
        // 上半部分：内容相关的功能入口
        MenuCard("我的帖子", Icons.Outlined.DynamicFeed, onClick = onMyPosts)
        MenuCard("我的收藏", Icons.Outlined.Favorite, onClick = onMyFavorites)
        MenuCard("关注与粉丝", Icons.Outlined.People, onClick = onFollowing)
        MenuCard("消息", Icons.AutoMirrored.Outlined.Chat, rightText = if (messageUnread > 0) "${messageUnread}条未读" else null, onClick = onMessages)
        MenuCard("阅读历史", Icons.Outlined.HistoryEdu, onClick = onMyHistory)
        MenuCard("书签笔记", Icons.Outlined.Bookmark, onClick = onBookmarksNotes)
        MenuCard("离线下载", Icons.Outlined.Download, rightText = "管理", onClick = onOfflineDownloads)

        // ── 系统设置区 ──
        // 使用次要色装饰线，与推荐区的主色下划线区分
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("系统设置", style = MaterialTheme.typography.headlineMedium)
            Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.secondary))
        }

        MenuCard("阅读成就", Icons.Outlined.EmojiEvents, rightText = "查看", onClick = onAchievements)
        MenuCard("阅读排行榜", Icons.Outlined.Leaderboard, rightText = "查看", onClick = onLeaderboard)
        // 管理员专属入口
        if (isAdmin) {
            MenuCard("管理后台", Icons.Outlined.AdminPanelSettings, rightText = "进入", onClick = onAdmin)
        }
        MenuCard("读书小组", Icons.Outlined.Groups, rightText = "加入", onClick = onBookGroups)
        MenuCard("阅读挑战", Icons.Outlined.Flag, rightText = "参与", onClick = onReadingChallenge)

        // ── 夜间模式开关 ──
        // 使用 ModernCard + Switch 组件，视觉上与其他菜单项统一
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

        // ── 更多系统设置菜单项 ──
        MenuCard("修改密码", Icons.Outlined.Lock, rightText = "安全", onClick = onChangePassword)
        MenuCard("AI 阅读报告", Icons.Outlined.AutoAwesome, rightText = "生成", onClick = onShelfSummary)
        MenuCard("字体设置", Icons.Outlined.FormatSize, rightText = "调整", onClick = onChangeFontSize)
        MenuCard("清理缓存", Icons.Outlined.DeleteSweep, rightText = cacheSize, onClick = onClearCache)

        // ── 退出登录按钮 ──
        // 渐变色全宽按钮，视觉突出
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

/**
 * 简单统计项组件（旧版，用于之前的实现兼容）
 *
 * @param icon    统计项图标
 * @param value   统计值文本
 * @param label   统计项名称
 * @param onClick 点击回调
 */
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

/**
 * 增强型统计项组件
 *
 * 用于"阅读统计卡"中的单项数据展示，采用"大号数值 + 单位 + 副标题"的三层结构。
 * 数值使用 headlineMedium 字号，强调数据的视觉权重。
 *
 * @param icon     统计项图标
 * @param value    统计值（已格式化的字符串，如 "12.3"）
 * @param unit     单位文本（如 "小时"、"本"、"字"）
 * @param subtitle 副标题（如 "阅读时长"、"阅读数量"）
 * @param onClick  点击回调
 */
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
        // 数值 + 单位水平排列，底部对齐
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(2.dp))
            Text(unit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 2.dp))
        }
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
    }
}

/**
 * 成就徽章组件
 *
 * 展示单个成就徽章，由圆形图标 + 下方标题组成。
 * 徽章背景色由 tint 参数控制，图标颜色由 iconTint 控制。
 *
 * @param title    徽章名称
 * @param icon     徽章图标
 * @param tint     徽章背景色
 * @param iconTint 图标颜色（默认 onPrimary，用于深色背景上的白色图标）
 */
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

/**
 * 菜单卡片组件
 *
 * 统一的菜单项 UI，用于功能入口和设置项。由图标 + 标题 + 右侧文本/箭头组成。
 * 右侧没有额外文本时显示右箭头图标；有文本时显示文本内容。
 *
 * @param title     菜单项标题
 * @param icon      菜单项图标
 * @param rightText 右侧显示的文本（如 "查看"、"12条未读"），null 时显示箭头图标
 * @param onClick   点击菜单项的回调，null 时不可点击
 */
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

/**
 * 格式化大数字为易读的缩略格式
 *
 * 将累计字数转换为带单位的简短文本：
 * - >= 1,000,000 显示为 "X.XM"（百万）
 * - >= 1,000 显示为 "X.XK"（千）
 * - 其他显示原始数字
 *
 * @param n 原始字数值
 * @return 格式化后的字符串
 */
private fun formatWords(n: Long): String {
    return when {
        n >= 1000000 -> "${n / 1000000}.${(n % 1000000) / 100000}M"
        n >= 1000 -> "${n / 1000}.${(n % 1000) / 100}K"
        else -> n.toString()
    }
}
