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
    var following by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var followingCount by remember { mutableStateOf(0L) }
    var followersCount by remember { mutableStateOf(0L) }
    var userProfile by remember { mutableStateOf<UserDto?>(null) }
    var userBookCount by remember { mutableStateOf(0) }
    var userReadingMinutes by remember { mutableStateOf(0L) }
    var userShelf by remember { mutableStateOf<List<com.bookmate.app.data.model.BookshelfItemDto>>(emptyList()) }
    val userPostsState = produceState(initialValue = emptyList<com.bookmate.app.data.model.PostDto>()) {
        value = repository?.getUserPosts(userId) ?: emptyList()
    }
    val userPosts = remember(userPostsState.value) { userPostsState.value }

    LaunchedEffect(userId) {
        loading = true
        repository?.let { repo ->
            following = repo.checkFollowing(currentUserId, userId)
            followingCount = repo.getFollowingCount(userId)
            followersCount = repo.getFollowersCount(userId)
            userProfile = repo.getUserProfile(userId)
            // Load reading stats for this user
            val stats = repo.getReadingStats(userId)
            userBookCount = stats?.totalBooksRead ?: 0
            userReadingMinutes = (stats?.totalMinutesRead ?: 0).toLong()
            // Load user's bookshelf
            userShelf = repo.getBookshelf(userId)
        }
        loading = false
    }

    val displayName = userProfile?.username ?: username

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
        item {
            ModernCard(
                modifier = Modifier.fillMaxWidth(),
                elevation = com.bookmate.app.ui.components.CardElevation.Medium
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientText(
                            text = displayName,
                            fontSize = 22.sp,
                            gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
                            fontWeight = FontWeight.Bold
                        )
                    }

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
                        enabled = !loading && currentUserId > 0,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        colors = if (following) {
                            listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
                        } else {
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                        }
                    ) {
                        Text(
                            if (following) "已关注" else "关注",
                            color = if (following) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                        )
                    }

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
                                com.bookmate.app.ui.components.BookCover3D(
                                    imageUrl = item.coverUrl,
                                    title = item.title,
                                    modifier = Modifier.width(80.dp).height(120.dp),
                                    showTitle = false
                                )
                                Text(
                                    item.title.take(8) + if (item.title.length > 8) "..." else "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                LinearProgressIndicator(
                                    progress = { item.progress / 100f },
                                    modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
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

        item {
            GradientText(
                text = "Ta 的动态",
                fontSize = 18.sp,
                gradientColors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary),
                fontWeight = FontWeight.Bold
            )
        }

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
