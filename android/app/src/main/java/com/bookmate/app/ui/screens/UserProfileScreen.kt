/**
 * 用户个人主页屏幕
 *
 * 该文件定义了 BookMate 应用中查看其他用户个人主页的 UI 组件。
 * 展示用户的基本信息（昵称、简介）、社交数据（关注/粉丝/动态数）、
 * 阅读数据（已读书籍数、阅读时长）、书架预览和动态列表。
 * 支持关注/取消关注和发送私信操作。
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.bookmate.app.data.model.UserDto
import com.bookmate.app.data.repo.BookmateRepository
import com.bookmate.app.ui.components.*
import kotlinx.coroutines.launch

/**
 * 用户个人主页主屏幕
 *
 * 展示其他用户的完整个人资料，包括：
 * - 基本信息卡片（昵称、关注/粉丝/动态数、已读/时长/简介、关注按钮）
 * - 书架预览（水平滚动，最多10本，含封面和阅读进度）
 * - 用户动态列表（摘要形式，可点击查看详情）
 *
 * @param userId 目标用户的 ID
 * @param currentUserId 当前登录用户 ID，为 0 时隐藏交互按钮
 * @param username 用户名（后备值）
 * @param avatarUrl 头像 URL（保留参数，当前未直接使用）
 * @param onBack 返回回调
 * @param repository 数据仓库实例
 * @param onPostClick 点击动态卡片时的回调，参数为动态 ID
 * @param onMessageClick 点击发消息按钮时的回调，参数为 (用户ID, 用户名)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    userId: Long,
    currentUserId: Long = 0L,
    username: String = "书友",
    @Suppress("UNUSED_PARAMETER") avatarUrl: String = "",
    onBack: () -> Unit = {},
    repository: BookmateRepository? = null,
    onPostClick: (Long) -> Unit = {},
    onMessageClick: (Long, String) -> Unit = { _, _ -> }
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // 关注状态：true 表示当前用户已关注目标用户
    var following by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    // 社交数据
    var followingCount by remember { mutableStateOf(0L) }
    var followersCount by remember { mutableStateOf(0L) }
    // 用户详细资料
    var userProfile by remember { mutableStateOf<UserDto?>(null) }
    // 阅读统计数据
    var userBookCount by remember { mutableStateOf(0) }
    var userReadingMinutes by remember { mutableStateOf(0L) }
    // 用户书架数据
    var userShelf by remember { mutableStateOf<List<com.bookmate.app.data.model.BookshelfItemDto>>(emptyList()) }
    // 异步加载用户动态列表
    val userPostsState = produceState(initialValue = emptyList<com.bookmate.app.data.model.PostDto>()) {
        value = repository?.getUserPosts(userId) ?: emptyList()
    }
    val userPosts = remember(userPostsState.value) { userPostsState.value }

    // 进入屏幕时加载用户各项数据
    LaunchedEffect(userId) {
        loading = true
        repository?.let { repo ->
            following = repo.checkFollowing(currentUserId, userId)
            followingCount = repo.getFollowingCount(userId)
            followersCount = repo.getFollowersCount(userId)
            userProfile = repo.getUserProfile(userId)
            // 加载该用户的阅读统计数据
            val stats = repo.getReadingStats(userId)
            userBookCount = stats?.totalBooksRead ?: 0
            userReadingMinutes = (stats?.totalMinutesRead ?: 0).toLong()
            // 加载该用户的书架
            userShelf = repo.getBookshelf(userId)
        }
        loading = false
    }

    val displayName = userProfile?.username ?: username

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏：显示目标用户名
        TopAppBar(
            title = { Text(displayName, maxLines = 1, color = MaterialTheme.colorScheme.onSurface) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 用户信息概览卡片
        item {
            ModernCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = com.bookmate.app.ui.components.CardElevation.Medium
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 昵称（渐变色文本）
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientText(
                            text = displayName,
                            fontSize = 22.sp,
                            gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 社交数据行：关注数 / 粉丝数 / 动态数
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(followingCount.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("关注", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(followersCount.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("粉丝", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(userPosts.size.toString(), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("动态", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // 阅读数据行：已读数 / 阅读时长 / 简介
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(userBookCount.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("已读", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val hours = userReadingMinutes / 60
                            Text("${hours}h", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("阅读时长", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val bioText = userProfile?.bio
                            Text(if (bioText.isNullOrBlank()) "—" else bioText.take(4), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("简介", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }

                    // 关注/取消关注按钮：使用 GradientButton，颜色根据关注状态变化
                    GradientButton(
                        onClick = {
                            scope.launch {
                                loading = true
                                repository?.let { repo ->
                                    if (following) {
                                        repo.unfollowUser(currentUserId, userId)
                                    } else {
                                        repo.followUser(currentUserId, userId)
                                    }
                                    following = !following
                                }
                                loading = false
                            }
                        },
                        enabled = !loading && currentUserId > 0, // 未登录或加载中禁用
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = if (following) {
                            // 已关注：灰色
                            listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                        } else {
                            // 未关注：主色
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                        }
                    ) {
                        Text(
                            if (following) "已关注" else "关注",
                            color = if (following) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                        )
                    }

                    // 发消息按钮：仅对非自己的用户显示
                    if (currentUserId > 0 && userId != currentUserId) {
                        OutlinedButton(
                            onClick = { onMessageClick(userId, displayName) },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("发消息", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // 用户书架预览：水平滚动，最多显示10本书
        if (userShelf.isNotEmpty()) {
            item {
                GradientText(
                    text = "Ta 的书架",
                    fontSize = 18.sp,
                    gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    userShelf.take(10).forEach { item ->
                        Card(
                            modifier = Modifier.width(120.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 3D 书籍封面
                                com.bookmate.app.ui.components.BookCover3D(
                                    imageUrl = item.coverUrl,
                                    title = item.title,
                                    modifier = Modifier.width(80.dp).height(120.dp),
                                    showTitle = false
                                )
                                // 书名（截取8字 + 省略号）
                                Text(
                                    item.title.take(8) + if (item.title.length > 8) "..." else "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                // 阅读进度条
                                LinearProgressIndicator(
                                    progress = { item.progress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                // 进度百分比
                                Text(
                                    "${item.progress}%",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 用户动态标题
        item {
            GradientText(
                text = "Ta 的动态",
                fontSize = 18.sp,
                gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
                fontWeight = FontWeight.Bold
            )
        }

        // 用户动态列表：显示摘要（50字截取），含点赞和评论数
        items(userPosts) { post ->
            ModernCard(
                modifier = Modifier.fillMaxWidth().clickable { onPostClick(post.id) },
                elevation = com.bookmate.app.ui.components.CardElevation.Small
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(post.content.take(50) + if (post.content.length > 50) "..." else "", fontWeight = FontWeight.Normal, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(post.createdAt.take(10), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        Row {
                            Text("${post.likes} 赞", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                            Spacer(Modifier.width(12.dp))
                            Text("${post.comments} 评论", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }
    }
}
