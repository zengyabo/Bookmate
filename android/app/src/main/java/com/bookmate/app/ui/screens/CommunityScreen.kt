package com.bookmate.app.ui.screens

import android.content.Intent
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.bookmate.app.data.model.CommunityPostUi
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.components.CardElevation
import com.bookmate.app.ui.theme.AppGradients
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun CommunityScreen(
    posts: List<CommunityPostUi>,
    loading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit = {},
    hasMore: Boolean = false,
    feedMode: String = "推荐",
    onFeedModeChange: (String) -> Unit = {},
    onCreatePost: () -> Unit,
    onLikePost: (Long) -> Unit = {},
    onCommentPost: (Long, String) -> Unit = { _, _ -> },
    onBookmarkPost: (Long) -> Unit = {},
    onUnbookmarkPost: (Long) -> Unit = {},
    bookmarkedPostIds: List<Long> = emptyList(),
    likedPostIds: Set<Long> = emptySet(),
    onSharePost: (Long) -> Unit = {},
    onReportPost: (Long, String) -> Unit = { _, _ -> },
    onPostClick: (Long) -> Unit = {},
    currentUserId: Long = 0L,
    repository: com.bookmate.app.data.repo.BookmateRepository? = null,
    onFollowUser: suspend (Long) -> Boolean = { false },
    onUnfollowUser: suspend (Long) -> Boolean = { false },
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current
    val pullRefreshState = rememberPullRefreshState(refreshing = loading, onRefresh = onRefresh)
    val currentTab = remember { mutableStateOf(feedMode) }
    val sessionStore = remember { com.bookmate.app.data.local.SessionStore(context) }
    val bookmarkedPosts = remember(bookmarkedPostIds) { mutableStateOf(bookmarkedPostIds.toMutableSet()) }
    val commentDialogPostId = remember { mutableStateOf<Long?>(null) }
    val commentText = remember { mutableStateOf("") }
    val shareDialogPostId = remember { mutableStateOf<Long?>(null) }
    val reportDialogPostId = remember { mutableStateOf<Long?>(null) }
    val followedAuthorIds = remember { mutableStateOf(sessionStore.getFollowedAuthorIds().toMutableSet()) }
    val followPendingIds = remember { mutableStateOf(mutableSetOf<Long>()) }
    var reviewsOnly by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(currentUserId, repository) {
        if (currentUserId <= 0L || repository == null) return@LaunchedEffect
        val following = repository.getFollowing(currentUserId)
        val ids = following.map { it.id }.toMutableSet()
        followedAuthorIds.value = ids
        sessionStore.saveFollowedAuthorIds(ids.toList())
    }

    val filteredPosts = remember(posts, reviewsOnly) {
        if (reviewsOnly) posts.filter { it.bookId != null } else posts
    }

    Box(modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GradientText(
                text = "Bookmate",
                fontSize = 24.sp,
                gradientColors = AppGradients.Primary,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f),
                    enabled = !loading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (loading) "刷新中..." else "刷新")
                }
            }

            GradientButton(
                onClick = onCreatePost,
                modifier = Modifier.fillMaxWidth(),
                colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("发布动态", color = MaterialTheme.colorScheme.onPrimary)
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                AppStatePanel(
                    state = AppLoadState.ERROR,
                    title = "加载失败",
                    subtitle = errorMessage,
                    onRetry = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!loading && filteredPosts.isEmpty() && posts.isEmpty() && errorMessage.isNullOrBlank()) {
                AppStatePanel(
                    state = AppLoadState.EMPTY,
                    title = "还没有动态",
                    subtitle = "成为第一个分享阅读感悟的人吧",
                    onRetry = onCreatePost,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("推荐", "最新", "热门", "精选", "关注").forEach { tab ->
                    AssistChip(
                        onClick = {
                            currentTab.value = tab
                            onFeedModeChange(tab)
                        },
                        label = { Text(tab) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (currentTab.value == tab) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            labelColor = if (currentTab.value == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = BorderStroke(1.dp, if (currentTab.value == tab) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                    )
                }
                Spacer(Modifier.weight(1f))
                FilterChip(
                    selected = reviewsOnly,
                    onClick = { reviewsOnly = !reviewsOnly },
                    label = { Text("书评", fontSize = 12.sp) },
                    leadingIcon = if (reviewsOnly) {
                        { Icon(Icons.Outlined.Check, null, modifier = Modifier.size(14.dp)) }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            if (!loading && filteredPosts.isEmpty()) {
                AppStatePanel(
                    state = AppLoadState.EMPTY,
                    title = if (reviewsOnly) "暂无书评" else "暂无动态",
                    subtitle = if (reviewsOnly) "试试切换其他标签" else "去发布你的第一条读书动态吧",
                    onRetry = onRefresh
                )
            }

            filteredPosts.forEach { post ->
                ModernCard(
                    modifier = Modifier.clickable { onPostClick(post.id) },
                    elevation = CardElevation.Small
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!post.authorAvatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = post.authorAvatarUrl,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(post.author, fontWeight = FontWeight.SemiBold)
                                    Text(post.createdAtLabel, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (currentUserId > 0 && currentUserId != post.authorId) {
                                    val isFollowed = followedAuthorIds.value.contains(post.authorId)
                                    OutlinedButton(
                                        onClick = {
                                            if (followPendingIds.value.contains(post.authorId)) return@OutlinedButton
                                            val wasFollowed = isFollowed
                                            val next = followedAuthorIds.value.toMutableSet().apply {
                                                if (wasFollowed) remove(post.authorId) else add(post.authorId)
                                            }
                                            followedAuthorIds.value = next
                                            followPendingIds.value = (followPendingIds.value + post.authorId).toMutableSet()

                                            scope.launch {
                                                runCatching {
                                                    if (wasFollowed) onUnfollowUser(post.authorId) else onFollowUser(post.authorId)
                                                }.onFailure {
                                                    val rollback = followedAuthorIds.value.toMutableSet().apply {
                                                        if (wasFollowed) add(post.authorId) else remove(post.authorId)
                                                    }
                                                    followedAuthorIds.value = rollback
                                                    snackbarHostState.showSnackbar(if (wasFollowed) "取消关注失败" else "关注失败")
                                                }.onSuccess {
                                                    sessionStore.saveFollowedAuthorIds(followedAuthorIds.value.toList())
                                                    snackbarHostState.showSnackbar(if (wasFollowed) "已取消关注" else "已关注")
                                                }
                                                followPendingIds.value = (followPendingIds.value - post.authorId).toMutableSet()
                                            }
                                        },
                                        modifier = Modifier.height(32.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        colors = if (isFollowed) ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ) else ButtonDefaults.outlinedButtonColors(
                                            contentColor = MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        Icon(
                                            if (isFollowed) Icons.Outlined.Check else Icons.Outlined.Add,
                                            null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (isFollowed) "已关注" else "加关注",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                                Icon(Icons.Outlined.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        PostContent(post.content, maxLines = 6, lineHeight = 24.sp)

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
                                    )
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                Modifier.size(20.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("AI 摘要", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(2.dp))
                                Text(post.aiSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, lineHeight = 18.sp)
                            }
                        }

                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Row(
                                modifier = Modifier.clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    sessionStore.saveLikedPostIds(likedPostIds.toList())
                                    onLikePost(post.id)
                                },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (post.id in likedPostIds) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    null,
                                    tint = if (post.id in likedPostIds) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    post.likes.toString(),
                                    fontSize = 12.sp,
                                    color = if (post.id in likedPostIds) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Row(
                                modifier = Modifier.clickable { onPostClick(post.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(post.comments.toString(), fontSize = 12.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            val isBookmarked = bookmarkedPosts.value.contains(post.id)
                            Icon(
                                if (isBookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                                null,
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        if (isBookmarked) {
                                            bookmarkedPosts.value.remove(post.id)
                                            onUnbookmarkPost(post.id)
                                        } else {
                                            bookmarkedPosts.value.add(post.id)
                                            onBookmarkPost(post.id)
                                        }
                                    }
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                Icons.Outlined.IosShare,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        shareDialogPostId.value = post.id
                                    }
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(
                                Icons.Outlined.Flag,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable {
                                        reportDialogPostId.value = post.id
                                    }
                            )
                        }
                    }
                }
            }

            if (posts.isNotEmpty() && hasMore) {
                OutlinedButton(
                    onClick = onLoadMore,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !loading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.ExpandMore, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (loading) "加载中..." else "加载更多")
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        PullRefreshIndicator(
            refreshing = loading,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    CommentDialog(
        postId = commentDialogPostId.value,
        commentText = commentText,
        onDismiss = { commentDialogPostId.value = null },
        onSubmit = { postId, text ->
            onCommentPost(postId, text)
            commentDialogPostId.value = null
        }
    )

    ShareDialog(
        postId = shareDialogPostId.value,
        context = context,
        postContent = "分享一条来自Bookmate的精彩动态",
        onDismiss = { shareDialogPostId.value = null },
        onShare = { postId ->
            onSharePost(postId)
            shareDialogPostId.value = null
        }
    )

    ReportDialog(
        postId = reportDialogPostId.value,
        onDismiss = { reportDialogPostId.value = null },
        onSubmit = { postId, reason ->
            onReportPost(postId, reason)
            reportDialogPostId.value = null
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentDialog(
    postId: Long?,
    commentText: MutableState<String>,
    onDismiss: () -> Unit,
    onSubmit: (Long, String) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    if (postId != null) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("发表评论", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))
                    
                    OutlinedTextField(
                        value = commentText.value,
                        onValueChange = { commentText.value = it },
                        placeholder = { Text("输入评论内容...") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (commentText.value.isNotBlank()) {
                                    onSubmit(postId, commentText.value)
                                    keyboardController?.hide()
                                }
                            }
                        )
                    )

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (commentText.value.isNotBlank()) {
                                    onSubmit(postId, commentText.value)
                                    keyboardController?.hide()
                                }
                            },
                            enabled = commentText.value.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("发表", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareDialog(
    postId: Long?,
    context: Context,
    postContent: String = "分享一条来自Bookmate的精彩动态",
    onDismiss: () -> Unit,
    onShare: (Long) -> Unit
) {
    if (postId != null) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("分享到", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                    
                    Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Pair("系统分享", Icons.Outlined.Share),
                            Pair("复制链接", Icons.Outlined.Link)
                        ).forEach { (label, icon) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    if (label == "系统分享") {
                                        val shareText = "$postContent\n\n打开Bookmate查看：http://[REDACTED-SERVER-IP]:8080/post/$postId"
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "分享到"))
                                        onShare(postId)
                                    } else {
                                        onShare(postId)
                                    }
                                }
                            ) {
                                Box(
                                    Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(label, fontSize = 12.sp)
                            }
                        }
                    }

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDialog(
    postId: Long?,
    onDismiss: () -> Unit,
    onSubmit: (Long, String) -> Unit
) {
    val selectedReason = remember { mutableStateOf("") }
    val reasons = listOf("垃圾广告", "色情低俗", "辱骂攻击", "虚假信息", "侵权内容", "其他")

    if (postId != null) {
        Dialog(onDismissRequest = onDismiss) {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("举报内容", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 12.dp))

                    reasons.forEach { reason ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { selectedReason.value = reason }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedReason.value == reason,
                                onClick = { selectedReason.value = reason }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(reason, fontSize = 14.sp)
                        }
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismiss) {
                            Text("取消")
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onSubmit(postId, selectedReason.value.ifBlank { "其他" }) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("提交举报", color = MaterialTheme.colorScheme.onError)
                        }
                    }
                }
            }
        }
    }
}