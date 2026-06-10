/**
 * 关注与粉丝列表屏幕
 *
 * 该文件定义了 BookMate 应用中查看关注列表和粉丝列表的 UI 组件。
 * 通过 Tab 切换"关注"和"粉丝"两个列表，每个用户条目显示头像、
 * 用户名、ID 和简介，支持点击查看用户主页和发送私信。
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.UserDto

/**
 * 关注与粉丝列表主屏幕
 *
 * 通过 Tab 切换显示当前用户的"关注"或"粉丝"列表。
 * 切换 Tab 或 userId 变化时自动重新加载对应数据。
 * 每个用户条目支持点击查看主页和发送私信。
 *
 * @param userId 要查看其关注/粉丝列表的用户 ID
 * @param onBack 返回回调
 * @param onUserClick 点击用户条目时的回调，参数为用户 ID
 * @param onMessageClick 点击私信按钮时的回调，参数为 (用户ID, 用户名)
 * @param loadFollowing 异步加载关注列表的挂起函数
 * @param loadFollowers 异步加载粉丝列表的挂起函数
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowListScreen(
    userId: Long,
    onBack: () -> Unit,
    onUserClick: (Long) -> Unit = {},
    onMessageClick: (Long, String) -> Unit = { _, _ -> },
    loadFollowing: suspend (Long) -> List<UserDto>,
    loadFollowers: suspend (Long) -> List<UserDto>
) {
    // 0 = 关注，1 = 粉丝
    var selectedTab by remember { mutableIntStateOf(0) }
    var following by remember { mutableStateOf<List<UserDto>>(emptyList()) }
    var followers by remember { mutableStateOf<List<UserDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    // userId 或 Tab 变化时重新加载
    LaunchedEffect(userId, selectedTab) {
        loading = true
        if (selectedTab == 0) {
            following = loadFollowing(userId)
        } else {
            followers = loadFollowers(userId)
        }
        loading = false
    }

    val list = if (selectedTab == 0) following else followers

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("关注与粉丝") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            }
        )

        // Tab 行：关注 / 粉丝，Tab 标签上显示各自数量
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("关注 (${following.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("粉丝 (${followers.size})") })
        }

        if (loading) {
            // 加载中
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (list.isEmpty()) {
            // 空状态：区分"无关注"和"无粉丝"
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.People, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (selectedTab == 0) "还没有关注任何人" else "还没有粉丝",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // 用户列表
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(list) { user ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onUserClick(user.id) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 用户头像：圆形，有 URL 则加载图片否则显示图标
                            Box(
                                Modifier.size(48.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!user.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = user.avatarUrl,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            // 用户信息：用户名、ID、简介
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(user.username, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                                    Text(
                                        "ID: ${user.id}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                if (!user.bio.isNullOrBlank()) {
                                    Text(user.bio, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                            // 私信按钮
                            IconButton(
                                onClick = { onMessageClick(user.id, user.username) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Chat, null,
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            // 右侧箭头指示
                            Icon(
                                Icons.Outlined.ChevronRight, null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            }
        }
    }
}
