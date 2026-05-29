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

private fun toggleCommentLikeInTree(list: List<CommentUi>, commentId: Long): List<CommentUi> {
    return list.map { c ->
        if (c.id == commentId) {
            c.copy(liked = !c.liked, likes = (if (c.liked) c.likes - 1 else c.likes + 1).coerceAtLeast(0))
        } else {
            c.copy(replies = toggleCommentLikeInTree(c.replies, commentId))
        }
    }
}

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
    var replyTarget by remember { mutableStateOf<CommentUi?>(null) }
    var replyInput by remember { mutableStateOf("") }
    var commentsList by remember(postId) { mutableStateOf(emptyList<CommentUi>()) }
    var refreshKey by remember(postId) { mutableIntStateOf(0) }
    LaunchedEffect(postId, refreshKey) {
        commentsList = loadComments()
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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

        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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

                        PostContent(content, lineHeight = 24.sp, fontSize = 16.sp)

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

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                            TextButton(onClick = {
                                scope.launch { listState.animateScrollToItem(1) }
                            }) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("$comments", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = onBookmark) {
                                Icon(Icons.Outlined.BookmarkBorder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                        }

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

            item {
                val actualCount = commentsList.sumOf { 1 + it.replies.size }
                Text("评论 ($actualCount)", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }

            items(commentsList) { comment ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CommentRow(comment, onLike = { id, liked ->
                            commentsList = toggleCommentLikeInTree(commentsList, id)
                            onCommentLike(id, liked)
                        })
                        TextButton(onClick = { replyTarget = comment }, contentPadding = PaddingValues(0.dp)) {
                            Text("回复", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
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
            IconButton(
                onClick = {
                    if (commentInput.isNotBlank()) {
                        onComment(commentInput)
                        commentInput = ""
                        refreshKey++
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

@Composable
private fun CommentRow(comment: CommentUi, onLike: ((Long, Boolean) -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(comment.author, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(comment.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(comment.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 20.sp)
            }
        }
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
