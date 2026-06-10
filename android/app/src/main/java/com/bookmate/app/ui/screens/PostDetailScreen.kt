/**
 * 动态详情屏幕
 *
 * 该文件定义了 BookMate 应用中"动态详情"功能的 UI 组件。
 * 用户可以查看动态的完整内容、AI 总结、相关书籍，以及评论列表。
 * 支持点赞、评论、回复评论、收藏和分享等操作。
 * 评论支持二级结构（评论 -> 回复）。
 *
 * 主要组件包括：
 * - CommentUi: 评论的 UI 数据模型（支持嵌套回复）
 * - toggleCommentLikeInTree: 在评论树中切换指定评论的点赞状态
 * - PostDetailScreen: 动态详情主屏幕
 * - CommentRow: 单条评论/回复的展示组件
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage

/**
 * 评论的 UI 数据模型
 *
 * 支持嵌套的树形结构：每条评论可以有多个回复（replies）。
 *
 * @param id 评论的唯一标识符
 * @param author 评论者用户名
 * @param content 评论内容
 * @param createdAt 创建时间
 * @param likes 点赞数
 * @param liked 当前用户是否已点赞
 * @param replies 该评论下的回复列表（二级结构）
 * @param authorAvatarUrl 评论者头像 URL
 */
data class CommentUi(
    val id: Long,
    val author: String,
    val content: String,
    val createdAt: String,
    val likes: Int,
    val liked: Boolean = false,
    val replies: List<CommentUi> = emptyList(),
    val authorAvatarUrl: String? = null
)

/**
 * 在评论树中递归切换指定评论的点赞状态
 *
 * 遍历评论列表（包括嵌套的回复），找到目标评论后切换其 liked 状态并更新点赞数。
 * 使用不可变数据模式：返回新的列表副本而不修改原数据。
 *
 * @param list 评论列表（可能包含嵌套 replies）
 * @param commentId 要切换点赞的评论 ID
 * @return 更新后的评论列表副本
 */
private fun toggleCommentLikeInTree(list: List<CommentUi>, commentId: Long): List<CommentUi> {
    return list.map { c ->
        if (c.id == commentId) {
            // 找到目标评论：切换点赞状态，更新点赞数
            c.copy(liked = !c.liked, likes = (if (c.liked) c.likes - 1 else c.likes + 1).coerceAtLeast(0))
        } else {
            // 递归搜索嵌套的回复
            c.copy(replies = toggleCommentLikeInTree(c.replies, commentId))
        }
    }
}

/**
 * 动态详情主屏幕
 *
 * 展示动态的完整内容（含 AI 总结）、操作栏（点赞/评论/收藏/分享）、
 * 相关书籍链接以及评论列表。底部固定输入框用于发布评论。
 * 支持对评论进行回复（二级评论），点击"回复"弹出对话框输入。
 *
 * @param postId 动态 ID
 * @param author 动态作者名
 * @param content 动态正文内容
 * @param aiSummary AI 生成的动态摘要
 * @param likes 点赞数
 * @param comments 评论数
 * @param createdAt 创建时间
 * @param onBack 返回回调
 * @param onLike 点赞回调
 * @param isLiked 当前用户是否已点赞
 * @param onComment 发布评论回调，参数为评论内容
 * @param onReply 回复评论回调，参数为 (被回复评论ID, 回复内容)
 * @param onBookmark 收藏回调
 * @param onShare 分享回调
 * @param onCommentLike 评论点赞回调，参数为 (评论ID, 当前点赞状态)
 * @param loadComments 异步加载评论列表的挂起函数
 * @param bookId 关联的书籍 ID（可选）
 * @param bookTitle 关联的书籍书名（可选）
 * @param onViewBook 点击查看书籍的回调
 * @param authorAvatarUrl 动态作者头像 URL
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(
    postId: Long,
    author: String,
    content: String,
    aiSummary: String,
    likes: Int,
    comments: Int,
    createdAt: String,
    onBack: () -> Unit,
    onLike: () -> Unit,
    isLiked: Boolean = false,
    onComment: (String) -> Unit,
    onReply: (Long, String) -> Unit,
    onBookmark: () -> Unit,
    onShare: () -> Unit,
    onCommentLike: (Long, Boolean) -> Unit = { _, _ -> },
    loadComments: suspend () -> List<CommentUi> = { emptyList() },
    bookId: Long? = null,
    bookTitle: String? = null,
    onViewBook: ((Long) -> Unit)? = null,
    authorAvatarUrl: String? = null,
    modifier: Modifier = Modifier
) {
    var commentInput by remember { mutableStateOf("") }
    // 当前正在回复的目标评论（非 null 时弹出回复对话框）
    var replyTarget by remember { mutableStateOf<CommentUi?>(null) }
    var replyInput by remember { mutableStateOf("") }
    // 评论列表本地状态（用于即时更新点赞 UI）
    var commentsList by remember(postId) { mutableStateOf(emptyList<CommentUi>()) }
    // 刷新计数器：发布评论或回复后自增以触发重新加载
    var refreshKey by remember(postId) { mutableIntStateOf(0) }
    LaunchedEffect(postId, refreshKey) {
        commentsList = loadComments()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏：标题 + 返回 + 分享
        TopAppBar(
            title = { Text("动态详情") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.IosShare, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 主内容：动态正文 + AI 总结 + 评论列表
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 动态正文卡片
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // 作者信息行：头像 + 用户名 + 时间 + 更多按钮
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // 作者头像：圆形，有 URL 则加载图片否则显示图标
                                Box(
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!authorAvatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = authorAvatarUrl,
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
                                    Text(author, fontWeight = FontWeight.SemiBold)
                                    Text(createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = onShare) {
                                Icon(Icons.Outlined.MoreHoriz, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        // 动态正文内容
                        PostContent(content, lineHeight = 24.sp, fontSize = 16.sp)

                        // AI 总结卡片：机器人图标 + 总结文本（primaryContainer 背景）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.SmartToy, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI 总结: $aiSummary", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, lineHeight = 20.sp)
                        }

                        // 操作按钮行：点赞、评论、收藏（均分宽度）
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 点赞按钮：已点赞时显示实心红心
                            TextButton(onClick = onLike) {
                                Icon(
                                    if (isLiked) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    null,
                                    tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("$likes", fontSize = 14.sp, color = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // 评论按钮：点击滚动到评论区
                            TextButton(onClick = {
                                scope.launch { listState.animateScrollToItem(1) }
                            }) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$comments", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // 收藏按钮
                            IconButton(onClick = onBookmark) {
                                Icon(Icons.Outlined.BookmarkBorder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }

                        // 关联书籍入口：仅在 bookId 和 onViewBook 都存在时显示
                        if (bookId != null && onViewBook != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                    .clickable { onViewBook(bookId) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    bookTitle?.let { "查看原书：《$it》" } ?: "查看原书",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 评论标题行：显示总评论数（含回复）
            item {
                val actualCount = commentsList.sumOf { 1 + it.replies.size }
                Text("评论 ($actualCount)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            // 评论列表：每条评论显示正文 + 回复按钮 + 嵌套回复
            items(commentsList) { comment ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 评论主体
                        CommentRow(comment, onLike = { id, liked ->
                            // 本地即时更新点赞状态（乐观更新）
                            commentsList = toggleCommentLikeInTree(commentsList, id)
                            onCommentLike(id, liked)
                        })
                        // 回复按钮
                        TextButton(onClick = { replyTarget = comment }, contentPadding = PaddingValues(0.dp)) {
                            Text("回复", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                        // 嵌套回复列表：左缩进显示
                        comment.replies.forEach { reply ->
                            Row(Modifier.padding(start = 18.dp)) {
                                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.13f))
                                    CommentRow(reply, onLike = { id, liked -> onCommentLike(id, liked) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // 底部固定评论输入栏：输入框 + 圆形发送按钮
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = commentInput,
                onValueChange = { commentInput = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("写下你的评论...", fontSize = 14.sp) },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.outline,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                singleLine = true
            )
            // 发送按钮：主色圆形背景，仅在有输入内容时可点击
            IconButton(
                onClick = {
                    if (commentInput.isNotBlank()) {
                        onComment(commentInput)
                        commentInput = ""
                        refreshKey++ // 触发评论列表刷新
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }

    // 回复评论对话框
    if (replyTarget != null) {
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("回复 ${replyTarget?.author.orEmpty()}") },
            text = {
                OutlinedTextField(
                    value = replyInput,
                    onValueChange = { replyInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("输入回复内容") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = replyTarget
                    if (target != null && replyInput.isNotBlank()) {
                        onReply(target.id, replyInput)
                        replyInput = ""
                        replyTarget = null
                        refreshKey++
                    }
                }) { Text("发送") }
            },
            dismissButton = {
                TextButton(onClick = { replyTarget = null }) { Text("取消") }
            }
        )
    }
}

/**
 * 单条评论/回复展示组件
 *
 * 显示评论者头像、用户名、时间、内容和点赞按钮。
 * 点赞状态通过 liked 属性控制图标样式和颜色。
 *
 * @param comment 评论数据
 * @param onLike 点赞回调，参数为 (评论ID, 当前点赞状态)
 */
@Composable
private fun CommentRow(comment: CommentUi, onLike: ((Long, Boolean) -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            // 评论者头像
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (!comment.authorAvatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = comment.authorAvatarUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(Modifier.width(8.dp))
            // 评论信息：作者 + 时间 + 内容
            Column {
                Text(comment.author, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(comment.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(comment.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
            }
        }
        // 点赞区域：心形图标 + 数字
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { onLike?.invoke(comment.id, comment.liked) }
        ) {
            Icon(
                if (comment.liked) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                null,
                tint = if (comment.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text("${comment.likes}", fontSize = 12.sp, color = if (comment.liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
