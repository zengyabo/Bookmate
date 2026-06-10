/**
 * 读书小组屏幕
 *
 * 该文件定义了 BookMate 应用中"读书小组"功能的所有 UI 组件。
 * 用户可以浏览、加入/退出读书小组，查看小组详情和讨论内容，
 * 并在小组内发送消息参与讨论。
 * 主要组件包括：
 * - BookGroupsScreen: 小组列表主屏幕
 * - BookGroupCard: 单个小组信息卡片
 */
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

/**
 * 读书小组主屏幕
 *
 * 以列表形式展示所有读书小组，支持加入/退出小组。
 * 点击小组卡片可弹出对话框查看小组详情和讨论内容，
 * 用户可以在讨论区发送消息或删除自己的消息。
 * 右下角提供创建新小组的浮动按钮。
 *
 * @param groups 小组数据列表
 * @param joinedGroupIds 当前用户已加入的小组 ID 集合，用于判断加入状态
 * @param onBack 点击返回按钮时的回调
 * @param onJoinGroup 加入/退出小组时的回调，参数为小组 ID
 * @param onCreateGroup 点击创建小组按钮时的回调
 * @param repository 数据仓库实例，用于加载讨论帖子和发送消息，为 null 时不进行网络操作
 * @param userId 当前登录用户的 ID，用于判断帖子是否为自己所发（可删除）
 */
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
    // 当前选中查看详情的小组
    var selectedGroup by remember { mutableStateOf<BookGroupDto?>(null) }
    // 选中小组的讨论帖子列表
    var groupPosts by remember { mutableStateOf<List<GroupPostDto>>(emptyList()) }
    // 新帖子输入框的内容
    var newPostContent by remember { mutableStateOf("") }
    // 讨论帖子是否正在加载
    var postsLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    /** 加载指定小组的讨论帖子 */
    fun loadPosts(groupId: Long) {
        scope.launch {
            postsLoading = true
            groupPosts = repository?.getGroupPosts(groupId) ?: emptyList()
            postsLoading = false
        }
    }

    // 使用 Box 布局：主内容和浮动按钮叠加
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部导航栏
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
                // 空状态：提示用户创建或加入小组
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
                // 小组列表：使用 LazyColumn 实现高效滚动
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
                                // 点击小组卡片查看详情：重置帖子列表和输入框，然后加载数据
                                selectedGroup = group
                                groupPosts = emptyList()
                                newPostContent = ""
                                loadPosts(group.id)
                            }
                        )
                    }
                    // 底部留白，避免被浮动按钮遮挡
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        // 右下角创建小组浮动按钮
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

        // Snackbar 提示
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // 小组详情与讨论对话框：当选中某个小组时显示
    selectedGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { selectedGroup = null },
            title = {
                // 标题行：小组名称 + 成员数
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
                    modifier = Modifier.heightIn(max = 400.dp), // 限制最大高度，防止对话框过大
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 小组简介
                    if (!group.description.isNullOrBlank()) {
                        Text(group.description, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    }
                    // 当前共读书籍标签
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
                        // 讨论内容加载中
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    } else if (groupPosts.isEmpty()) {
                        // 暂无讨论
                        Text(
                            "暂无讨论，来发第一条消息吧",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    } else {
                        // 显示讨论帖子列表
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(groupPosts) { post ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    // 帖子头部：用户名 + 时间 + 删除按钮（仅自己的帖子）
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            post.username,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            post.createdAt.take(16), // 截取前16字符显示时间
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                        )
                                        Spacer(Modifier.weight(1f))
                                        // 仅自己发的帖子可删除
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
                                    // 帖子内容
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

                    // 发帖输入区域：输入框 + 发送按钮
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
                        // 发送按钮：仅在有输入内容时可点击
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

/**
 * 单个读书小组的信息卡片
 *
 * 展示小组名称、共读书籍、状态标签、简介、成员数和加入/退出按钮。
 * 点击卡片主体可查看小组详情。
 *
 * @param group 小组数据
 * @param isJoined 当前用户是否已加入该小组
 * @param onJoin 点击加入/退出按钮时的回调
 * @param onDetail 点击卡片查看详情时的回调
 */
@Composable
fun BookGroupCard(group: BookGroupDto, isJoined: Boolean = false, onJoin: () -> Unit, onDetail: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        onClick = onDetail
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 第一行：小组图标 + 名称/共读书籍 + 状态标签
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
                    // 如果有共读书籍则显示
                    if (group.currentBook.isNotBlank()) {
                        Text(
                            "共读: ${group.currentBook}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                // 小组状态标签（如"活跃"、"已结束"等）
                AssistChip(
                    onClick = { /* 仅作为状态标签展示，不可点击 */ },
                    label = {
                        Text(
                            group.status,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            // 小组简介（最多显示2行）
            if (!group.description.isNullOrBlank()) {
                Text(
                    group.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                Spacer(Modifier.height(10.dp))
            }

            // 底部行：成员数 + 加入/退出按钮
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
                // 按钮颜色根据加入状态变化：已加入显示次要色（取消加入），未加入显示主色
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
