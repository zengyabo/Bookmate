/**
 * CommunityScreen.kt — BookMate 社区页面
 *
 * 本文件实现了 BookMate 社交阅读平台的核心社区功能 UI。
 * 社区页面是用户分享阅读感悟、互动交流的主要场所。
 *
 * 页面结构（从上到下）：
 * 1. 品牌标题（渐变色）
 * 2. 刷新按钮
 * 3. "发布动态"按钮（渐变色填充）
 * 4. 错误/空状态提示
 * 5. 动态流标签栏（推荐/最新/热门/精选/关注）+ 书评筛选
 * 6. 帖子列表（每篇帖子包含作者信息、内容、AI 摘要、点赞/评论/收藏/分享/举报）
 * 7. 加载更多按钮
 * 8. 下拉刷新指示器
 * 9. Snackbar 消息提示
 * 10. 评论/分享/举报对话框
 *
 * 设计理念：
 * - 采用"信息流"设计，边滚动边加载
 * - 集成 AI 摘要功能，每条帖子自动生成 AI 摘要
 * - 支持关注/取消关注作者，带乐观更新和失败回滚
 * - 触觉反馈（Haptic Feedback）增强交互体验
 * - 使用实验性 Material 3 API 实现下拉刷新
 */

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

/**
 * 社区页面主组件
 *
 * 渲染社区动态流，包含帖子列表、标签筛选、互动操作（点赞/评论/收藏/分享/举报）
 * 和关注管理等功能。支持下拉刷新和触觉反馈。
 *
 * @param posts             当前展示的动态列表（由父级 ViewModel 根据标签和筛选条件提供）
 * @param loading           是否正在加载中
 * @param errorMessage      加载错误信息（非空时展示错误面板）
 * @param onRefresh         下拉刷新回调
 * @param onLoadMore        加载更多回调（滚动到底部时触发）
 * @param hasMore           是否还有更多内容可加载
 * @param feedMode          当前动态流模式（推荐/最新/热门/精选/关注）
 * @param onFeedModeChange  切换动态流模式时的回调
 * @param onCreatePost      点击"发布动态"按钮的回调
 * @param onLikePost        点赞某条帖子的回调，传入帖子 ID
 * @param onCommentPost     发表评论的回调，传入帖子 ID 和评论内容
 * @param onBookmarkPost    收藏某条帖子的回调
 * @param onUnbookmarkPost  取消收藏某条帖子的回调
 * @param bookmarkedPostIds 当前已收藏的帖子 ID 列表
 * @param likedPostIds      当前已点赞的帖子 ID 集合
 * @param onSharePost       分享帖子的回调
 * @param onReportPost      举报帖子的回调，传入帖子 ID 和举报原因
 * @param onPostClick       点击帖子进入详情的回调
 * @param currentUserId     当前登录用户 ID（用于判断是否显示关注按钮等）
 * @param repository        数据仓库实例（用于加载关注关系等）
 * @param onFollowUser      关注用户的挂起函数，返回操作是否成功
 * @param onUnfollowUser    取消关注用户的挂起函数，返回操作是否成功
 * @param modifier          可选的 Modifier
 */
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
    // ── 本地状态变量 ──
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptic = LocalHapticFeedback.current  // 触觉反馈控制器
    val pullRefreshState = rememberPullRefreshState(refreshing = loading, onRefresh = onRefresh)
    val currentTab = remember { mutableStateOf(feedMode) }
    val sessionStore = remember { com.bookmate.app.data.local.SessionStore(context) }
    val bookmarkedPosts = remember(bookmarkedPostIds) { mutableStateOf(bookmarkedPostIds.toMutableSet()) }
    val commentDialogPostId = remember { mutableStateOf<Long?>(null) }  // 评论对话框的目标帖子 ID
    val commentText = remember { mutableStateOf("") }  // 评论输入框文本
    val shareDialogPostId = remember { mutableStateOf<Long?>(null) }  // 分享对话框的目标帖子 ID
    val reportDialogPostId = remember { mutableStateOf<Long?>(null) }  // 举报对话框的目标帖子 ID
    val followedAuthorIds = remember { mutableStateOf(sessionStore.getFollowedAuthorIds().toMutableSet()) }
    val followPendingIds = remember { mutableStateOf(mutableSetOf<Long>()) }  // 正在处理关注操作的作者 ID 集合
    var reviewsOnly by remember { mutableStateOf(false) }  // 是否仅显示书评帖子
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }  // Snackbar 消息提示状态

    // ── 从服务器加载关注关系（异步） ──
    LaunchedEffect(currentUserId, repository) {
        if (currentUserId <= 0L || repository == null) return@LaunchedEffect
        val following = repository.getFollowing(currentUserId)
        val ids = following.map { it.id }.toMutableSet()
        followedAuthorIds.value = ids
        sessionStore.saveFollowedAuthorIds(ids.toList())  // 持久化保存到本地
    }

    // ── 书评筛选过滤 ──
    // 当 reviewsOnly 为 true 时，仅显示包含 bookId 的帖子（即书评）
    val filteredPosts = remember(posts, reviewsOnly) {
        if (reviewsOnly) posts.filter { it.bookId != null } else posts
    }

    // ── 页面主体：带下拉刷新的纵向滚动布局 ──
    Box(modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 品牌标题（渐变色）
            GradientText(
                text = "Bookmate",
                fontSize = 24.sp,
                gradientColors = AppGradients.Primary,
                fontWeight = FontWeight.Bold
            )

            // 刷新按钮行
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

            // 发布动态按钮：渐变色填充 + 编辑图标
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

            // 错误状态面板
            if (!errorMessage.isNullOrBlank()) {
                AppStatePanel(
                    state = AppLoadState.ERROR,
                    title = "加载失败",
                    subtitle = errorMessage,
                    onRetry = onRefresh,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 空状态面板：无动态时引导用户发布第一条
            if (!loading && filteredPosts.isEmpty() && posts.isEmpty() && errorMessage.isNullOrBlank()) {
                AppStatePanel(
                    state = AppLoadState.EMPTY,
                    title = "还没有动态",
                    subtitle = "成为第一个分享阅读感悟的人吧",
                    onRetry = onCreatePost,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // ── 动态流标签栏（推荐/最新/热门/精选/关注） ──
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
                // 书评筛选 Chip：选中时显示对勾图标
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

            // 筛选后无结果时的空状态提示
            if (!loading && filteredPosts.isEmpty()) {
                AppStatePanel(
                    state = AppLoadState.EMPTY,
                    title = if (reviewsOnly) "暂无书评" else "暂无动态",
                    subtitle = if (reviewsOnly) "试试切换其他标签" else "去发布你的第一条读书动态吧",
                    onRetry = onRefresh
                )
            }

            // ── 帖子列表 ──
            filteredPosts.forEach { post ->
                ModernCard(
                    modifier = Modifier.clickable { onPostClick(post.id) },
                    elevation = CardElevation.Small
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // ── 作者信息行 ──
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 左侧：头像 + 用户名 + 发布时间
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
                            // 右侧：关注按钮 + 更多菜单图标
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // 仅对非本人显示关注/取消关注按钮
                                if (currentUserId > 0 && currentUserId != post.authorId) {
                                    val isFollowed = followedAuthorIds.value.contains(post.authorId)
                                    OutlinedButton(
                                        onClick = {
                                            // 防抖：正在处理中则忽略点击
                                            if (followPendingIds.value.contains(post.authorId)) return@OutlinedButton
                                            val wasFollowed = isFollowed
                                            // 乐观更新：立即切换 UI 状态
                                            val next = followedAuthorIds.value.toMutableSet().apply {
                                                if (wasFollowed) remove(post.authorId) else add(post.authorId)
                                            }
                                            followedAuthorIds.value = next
                                            followPendingIds.value = (followPendingIds.value + post.authorId).toMutableSet()

                                            scope.launch {
                                                runCatching {
                                                    if (wasFollowed) onUnfollowUser(post.authorId) else onFollowUser(post.authorId)
                                                }.onFailure {
                                                    // 失败时回滚 UI 状态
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

                        // ── 帖子正文 ──
                        // 最多显示 6 行，超出部分省略
                        PostContent(post.content, maxLines = 6, lineHeight = 24.sp)

                        // ── AI 摘要卡片 ──
                        // 水平渐变背景 + AI 图标，突出机器生成的摘要内容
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

                        // ── 互动操作栏（点赞/评论/收藏/分享/举报） ──
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            // 点赞按钮：点赞后显示实心红心，带触觉反馈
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
                            // 评论按钮：点击进入帖子详情页查看评论
                            Row(
                                modifier = Modifier.clickable { onPostClick(post.id) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(post.comments.toString(), fontSize = 12.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            // 收藏按钮：切换收藏状态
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
                            // 分享按钮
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
                            // 举报按钮（半透明，弱化视觉权重）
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

            // ── 加载更多按钮 ──
            // 仅在有更多内容可加载时显示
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

        // ── 下拉刷新指示器 ──
        PullRefreshIndicator(
            refreshing = loading,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // ── Snackbar 消息提示 ──
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // ── 评论对话框 ──
    CommentDialog(
        postId = commentDialogPostId.value,
        commentText = commentText,
        onDismiss = { commentDialogPostId.value = null },
        onSubmit = { postId, text ->
            onCommentPost(postId, text)
            commentDialogPostId.value = null
        }
    )

    // ── 分享对话框 ──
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

    // ── 举报对话框 ──
    ReportDialog(
        postId = reportDialogPostId.value,
        onDismiss = { reportDialogPostId.value = null },
        onSubmit = { postId, reason ->
            onReportPost(postId, reason)
            reportDialogPostId.value = null
        }
    )
}

/**
 * 评论对话框
 *
 * 当用户点击帖子的评论图标时弹出，允许用户输入并提交评论内容。
 * 支持键盘 IME Action（按回车直接发送）和按钮提交两种方式。
 *
 * @param postId       要评论的帖子 ID（null 时不显示对话框）
 * @param commentText  评论输入框文本状态（双向绑定）
 * @param onDismiss    关闭对话框的回调
 * @param onSubmit     提交评论的回调，传入帖子 ID 和评论内容
 */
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
                            enabled = commentText.value.isNotBlank(),  // 内容为空时禁用发送按钮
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

/**
 * 分享对话框
 *
 * 当用户点击帖子的分享图标时弹出，提供"系统分享"和"复制链接"两种分享方式。
 * 系统分享通过 Android Intent 调用系统分享菜单。
 *
 * @param postId      要分享的帖子 ID（null 时不显示对话框）
 * @param context     Android 上下文（用于启动系统分享 Intent）
 * @param postContent 分享文本内容
 * @param onDismiss   关闭对话框的回调
 * @param onShare     分享完成后的回调
 */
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

                    // 分享选项：系统分享 / 复制链接
                    Row(horizontalArrangement = Arrangement.SpaceAround, modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Pair("系统分享", Icons.Outlined.Share),
                            Pair("复制链接", Icons.Outlined.Link)
                        ).forEach { (label, icon) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    if (label == "系统分享") {
                                        // 构造分享文本并调用系统分享 Intent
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

/**
 * 举报对话框
 *
 * 当用户点击帖子的举报图标时弹出，提供预设的举报原因列表供用户选择。
 * 使用 RadioButton 单选模式，每个原因一项。
 *
 * @param postId    要举报的帖子 ID（null 时不显示对话框）
 * @param onDismiss 关闭对话框的回调
 * @param onSubmit  提交举报的回调，传入帖子 ID 和举报原因
 */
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

                    // 举报原因列表（单选）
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
                        // 提交按钮使用错误色，表明操作的严重性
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
