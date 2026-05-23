package com.bookmate.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.BookGroupDto
import com.bookmate.app.data.model.GroupPostDto
import com.bookmate.app.data.repo.BookmateRepository
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookGroupsScreen(
    groups: List<BookGroupDto>,
    joinedGroupIds: Set<Long> = emptySet(),
    onBack: () -> Unit,
    onJoinGroup: (Long) -> Unit,
    onCreateGroup: () -> Unit = {},
    repository: BookmateRepository? = null,
    userId: Long = 0L
) {
    var selectedGroup by remember { mutableStateOf<BookGroupDto?>(null) }
    var groupPosts by remember { mutableStateOf<List<GroupPostDto>>(emptyList()) }
    var newPostContent by remember { mutableStateOf("") }
    var postsLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    fun loadPosts(groupId: Long) {
        scope.launch {
            postsLoading = true
            groupPosts = repository?.getGroupPosts(groupId) ?: emptyList()
            postsLoading = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = { Text("读书小组") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )

            if (groups.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Outlined.Groups,
                            null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text("暂无读书小组", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "创建或加入一个小组开始共读",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = onCreateGroup) {
                            Text("创建小组")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(groups) { group ->
                        val isJoined = joinedGroupIds.contains(group.id)
                        BookGroupCard(
                            group = group,
                            isJoined = isJoined,
                            onJoin = { onJoinGroup(group.id) },
                            onDetail = {
                                selectedGroup = group
                                groupPosts = emptyList()
                                newPostContent = ""
                                loadPosts(group.id)
                            }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateGroup,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary
        ) {
            Icon(Icons.Outlined.Add, null, tint = MaterialTheme.colorScheme.onPrimary)
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // Group detail + discussion dialog
    selectedGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { selectedGroup = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(group.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(
                        "${group.memberCount}人",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!group.description.isNullOrBlank()) {
                        Text(group.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    Row {
                        AssistChip(
                            onClick = {},
                            label = { Text("共读: ${group.currentBook.ifBlank { "未定" }}") },
                            leadingIcon = { Icon(Icons.Outlined.AutoStories, null, modifier = Modifier.size(16.dp)) }
                        )
                    }

                    HorizontalDivider()

                    Text("小组讨论", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)

                    if (postsLoading) {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    } else if (groupPosts.isEmpty()) {
                        Text(
                            "暂无讨论，来发第一条消息吧",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(groupPosts) { post ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            post.username,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            post.createdAt.take(16),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                        Spacer(Modifier.weight(1f))
                                        if (post.userId == userId) {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        if (repository?.deleteGroupPost(group.id, post.id, userId) == true) {
                                                            loadPosts(group.id)
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                                            }
                                        }
                                    }
                                    Text(
                                        post.content,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Post input
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = newPostContent,
                            onValueChange = { newPostContent = it },
                            placeholder = { Text("说点什么...", fontSize = 13.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (newPostContent.isNotBlank()) {
                                    scope.launch {
                                        val result = repository?.createGroupPost(group.id, userId, newPostContent)
                                        if (result != null) {
                                            newPostContent = ""
                                            loadPosts(group.id)
                                        }
                                    }
                                }
                            },
                            enabled = newPostContent.isNotBlank()
                        ) {
                            Icon(Icons.Outlined.Send, null,
                                tint = if (newPostContent.isNotBlank()) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedGroup = null }) { Text("关闭") }
            }
        )
    }
}

@Composable
fun BookGroupCard(group: BookGroupDto, isJoined: Boolean = false, onJoin: () -> Unit, onDetail: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onDetail
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.Groups, null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        group.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (group.currentBook.isNotBlank()) {
                        Text(
                            "共读: ${group.currentBook}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                AssistChip(
                    onClick = { /* status badge */ },
                    label = {
                        Text(
                            group.status,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            if (!group.description.isNullOrBlank()) {
                Text(
                    group.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Person, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${group.memberCount} 名成员",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { onJoin() },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isJoined) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        if (isJoined) "取消加入" else "加入小组",
                        fontSize = MaterialTheme.typography.labelMedium.fontSize,
                        color = if (isJoined) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
