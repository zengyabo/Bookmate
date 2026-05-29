package com.bookmate.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.repo.BookmateRepository
import com.bookmate.app.ui.theme.AdminColors
import com.bookmate.app.ui.theme.AdminTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    onBack: () -> Unit,
    repository: BookmateRepository,
    userId: Long
) {
    AdminTheme {
        AdminScreenContent(onBack = onBack, repository = repository, userId = userId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminScreenContent(
    onBack: () -> Unit,
    repository: BookmateRepository,
    userId: Long
) {
    var currentTab by remember { mutableStateOf(0) }
    val tabs = listOf("概览", "举报", "动态", "评论", "用户", "书籍", "配置")
    val scope = rememberCoroutineScope()

    var stats by remember { mutableStateOf<Map<String, Any>?>(null) }
    var reports by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var reportsLoading by remember { mutableStateOf(false) }
    var posts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var postsLoading by remember { mutableStateOf(false) }
    var comments by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var commentsLoading by remember { mutableStateOf(false) }
    var users by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var usersLoading by remember { mutableStateOf(false) }
    var books by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var booksLoading by remember { mutableStateOf(false) }
    var configs by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var configsLoading by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf<String?>(null) }

    fun loadStats() { scope.launch { stats = repository.getAdminStats(userId) } }
    fun loadReports() { scope.launch { reportsLoading = true; reports = repository.getAdminReports(userId); reportsLoading = false } }
    fun loadPosts() { scope.launch { postsLoading = true; posts = repository.getAdminPosts(userId); postsLoading = false } }
    fun loadComments() { scope.launch { commentsLoading = true; comments = repository.getAdminComments(userId); commentsLoading = false } }
    fun loadUsers() { scope.launch { usersLoading = true; users = repository.getAdminUsers(userId); usersLoading = false } }
    fun loadBooks() { scope.launch { booksLoading = true; books = repository.getAdminBooks(userId); booksLoading = false } }
    fun loadConfigs() { scope.launch { configsLoading = true; configs = repository.getSystemConfig(userId); configsLoading = false } }

    LaunchedEffect(currentTab) {
        when (currentTab) {
            0 -> loadStats()
            1 -> loadReports()
            2 -> loadPosts()
            3 -> loadComments()
            4 -> loadUsers()
            5 -> loadBooks()
            6 -> loadConfigs()
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ── Header bar (distinct from user-facing TopAppBar) ──
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            tonalElevation = 0.dp
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Admin badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AdminColors.badgeAdmin.copy(alpha = 0.12f)
                ) {
                    Text(
                        "ADMIN",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.badgeAdmin,
                        letterSpacing = 1.sp
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    "管理后台",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                // Quick status dot
                Box(
                    Modifier.size(8.dp).clip(RoundedCornerShape(4.dp))
                        .background(AdminColors.statGreen)
                )
                Spacer(Modifier.width(6.dp))
                Text("运行中", fontSize = 11.sp,
                    color = AdminColors.statGreen,
                    fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(8.dp))
            }
        }

        // ── Tab row (border-bottom style) ──
        ScrollableTabRow(
            selectedTabIndex = currentTab,
            edgePadding = 16.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
            indicator = { tabPositions ->
                if (currentTab < tabPositions.size) {
                    Box(
                        Modifier
                            .tabIndicatorOffset(tabPositions[currentTab])
                            .height(3.dp)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        ) {
            tabs.forEachIndexed { idx, name ->
                Tab(
                    selected = currentTab == idx,
                    onClick = { currentTab = idx },
                    text = {
                        Text(
                            name,
                            fontWeight = if (currentTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            color = if (currentTab == idx) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )
            }
        }

        // ── Tip bar ──
        tip?.let {
            Surface(
                color = AdminColors.statGreen.copy(alpha = 0.08f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = AdminColors.statGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(it, fontSize = 12.sp, color = AdminColors.statGreen, fontWeight = FontWeight.Medium)
                }
            }
            LaunchedEffect(it) { kotlinx.coroutines.delay(2500); tip = null }
        }

        // ── Content area ──
        Box(Modifier.fillMaxSize()) {
            when (currentTab) {
                0 -> DashboardTab(stats)
                1 -> ReportsTab(reports, reportsLoading, onResolve = { id, act ->
                    scope.launch { repository.resolveReport(id, userId, act); tip = if (act == "resolved") "已忽略" else "已删除"; loadReports(); loadStats() }
                })
                2 -> PostsTab(posts, postsLoading, onDelete = { id ->
                    scope.launch { repository.deletePostAdmin(id, userId); tip = "动态已删除"; loadPosts(); loadStats() }
                })
                3 -> CommentsTab(comments, commentsLoading, onDelete = { id ->
                    scope.launch { repository.deleteCommentAdmin(id, userId); tip = "评论已删除"; loadComments(); loadStats() }
                })
                4 -> UsersTab(users, usersLoading, onSetRole = { id, role ->
                    scope.launch { repository.setUserRole(id, userId, role); tip = "角色已更新"; loadUsers() }
                }, onDeleteUser = { id ->
                    scope.launch { repository.deleteUserAdmin(id, userId); tip = "用户已删除"; loadUsers(); loadStats() }
                })
                5 -> BooksTab(books, booksLoading, onDelete = { id ->
                    scope.launch { repository.deleteBookAdmin(id, userId); tip = "书籍已删除"; loadBooks() }
                }, onAdd = { body ->
                    scope.launch { repository.addBookAdmin(userId, body); tip = "书籍已添加"; loadBooks() }
                })
                6 -> ConfigTab(configs, configsLoading, onSave = { k, v ->
                    scope.launch { repository.updateSystemConfig(k, userId, v); tip = "配置已更新"; loadConfigs() }
                })
            }
        }
    }
}

// ──────────────────── Dashboard ────────────────────
@Composable
private fun DashboardTab(stats: Map<String, Any>?) {
    if (stats == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("数据概览", fontWeight = FontWeight.Bold, fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Default)

        // 2x2 stat grid — data-dashboard style
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Modifier.weight(1f), stats["totalUsers"].toString(), "注册用户", AdminColors.statBlue, Icons.Outlined.People)
            StatCard(Modifier.weight(1f), stats["totalPosts"].toString(), "动态总数", AdminColors.statGreen, Icons.Outlined.DynamicFeed)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Modifier.weight(1f), stats["totalComments"].toString(), "评论总数", AdminColors.statOrange, Icons.Outlined.ChatBubbleOutline)
            StatCard(Modifier.weight(1f), stats["pendingReports"].toString(), "待处理举报",
                if ((stats["pendingReports"] as? Number)?.toInt() ?: 0 > 0) AdminColors.statRed else AdminColors.statGreen,
                Icons.Outlined.Report)
        }
    }
}

@Composable
private fun StatCard(modifier: Modifier, value: String, label: String, accent: Color, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Default)
                Text(label, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Default)
            }
        }
    }
}

// ──────────────────── Reports ────────────────────
@Composable
private fun ReportsTab(reports: List<Map<String, Any>>, loading: Boolean, onResolve: (Long, String) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (reports.isEmpty()) {
        AdminEmpty("暂无待处理举报", Icons.Outlined.CheckCircle)
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(reports) { report ->
            val id = (report["id"] as? Number)?.toLong() ?: return@items
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Flag, null, tint = AdminColors.statRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("举报人: ${report["reporterUsername"]?.toString() ?: "匿名"}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Text(report["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("被举报: ${report["targetAuthorName"]?.toString() ?: "未知"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = RoundedCornerShape(6.dp), color = AdminColors.statRed.copy(alpha = 0.06f)) {
                        Text("理由: ${report["reason"]?.toString() ?: ""}", modifier = Modifier.padding(8.dp),
                            fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AdminColors.statRed)
                    }
                    val content = report["targetContent"]?.toString()?.take(100) ?: ""
                    if (content.isNotBlank()) Text(content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onResolve(id, "resolved") }, shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) { Text("忽略", fontSize = 12.sp) }
                        Button(onClick = { onResolve(id, "delete") }, shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statRed)
                        ) { Text("删除内容", fontSize = 12.sp, color = Color.White) }
                    }
                }
            }
        }
    }
}

// ──────────────────── Posts ────────────────────
@Composable
private fun PostsTab(posts: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (posts.isEmpty()) { AdminEmpty("暂无动态", Icons.Outlined.DynamicFeed); return }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(posts) { post ->
            val id = (post["id"] as? Number)?.toLong() ?: return@items
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                                Text("${(post["id"] as? Number)?.toInt() ?: 0}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(post["authorName"]?.toString() ?: "未知", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                        Text(post["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(post["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 20.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Favorite, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(3.dp))
                                Text("${(post["likes"] as? Number)?.toInt() ?: 0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(3.dp))
                                Text("${(post["comments"] as? Number)?.toInt() ?: 0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Button(onClick = { onDelete(id) }, shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) { Text("删除", fontSize = 12.sp, color = Color.White) }
                    }
                }
            }
        }
    }
}

// ──────────────────── Comments ────────────────────
@Composable
private fun CommentsTab(comments: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (comments.isEmpty()) { AdminEmpty("暂无评论", Icons.Outlined.ChatBubbleOutline); return }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(comments) { comment ->
            val id = (comment["id"] as? Number)?.toLong() ?: return@items
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(comment["authorName"]?.toString() ?: "未知", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(comment["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("#$id", fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text("动态: ${comment["postId"]}", fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    Text(comment["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Button(onClick = { onDelete(id) }, shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statRed),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("删除", fontSize = 12.sp, color = Color.White) }
                }
            }
        }
    }
}

// ──────────────────── Users ────────────────────
@Composable
private fun UsersTab(users: List<Map<String, Any>>, loading: Boolean, onSetRole: (Long, String) -> Unit, onDeleteUser: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(users) { user ->
            val id = (user["id"] as? Number)?.toLong() ?: return@items
            val username = user["username"]?.toString() ?: ""
            val account = user["account"]?.toString() ?: ""
            val role = user["role"]?.toString() ?: "user"
            val bio = user["bio"]?.toString() ?: ""
            val roleColor = when (role) { "admin" -> AdminColors.badgeAdmin; "mod" -> AdminColors.badgeMod; else -> AdminColors.badgeUser }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(roleColor.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(username.take(1).uppercase(), fontWeight = FontWeight.Bold, color = roleColor, fontSize = 16.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(username, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text("@$account", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                            }
                        }
                        Surface(shape = RoundedCornerShape(6.dp), color = roleColor.copy(alpha = 0.1f)) {
                            Text(
                                when(role) { "admin" -> "管理员"; "mod" -> "版主"; else -> "用户" },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = roleColor
                            )
                        }
                    }
                    if (bio.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                            Text(bio, modifier = Modifier.padding(10.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (role != "admin") {
                            TextButton(onClick = { onSetRole(id, "admin") }) { Text("设为管理员", fontSize = 12.sp) }
                        } else {
                            TextButton(onClick = { onSetRole(id, "user") }) { Text("取消管理员", fontSize = 12.sp) }
                        }
                        if (role != "admin") {
                            TextButton(onClick = { onDeleteUser(id) }) {
                                Text("删除用户", fontSize = 12.sp, color = AdminColors.statRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ──────────────────── Books ────────────────────
@Composable
private fun BooksTab(books: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit, onAdd: (Map<String, Any>) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Button(
                    onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statBlue),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(Icons.Outlined.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加书籍", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            if (books.isEmpty()) { item { AdminEmpty("暂无书籍", Icons.AutoMirrored.Outlined.LibraryBooks) } }
            items(books) { book ->
                val id = (book["id"] as? Number)?.toLong() ?: return@items
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(book["title"]?.toString() ?: "", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${book["author"]}  ·  ${book["category"]}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Star, null, tint = AdminColors.statOrange, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("${book["rating"]}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${book["pageCount"]}页", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${book["readerCount"]}人读过", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDelete(id) }) {
                            Icon(Icons.Outlined.Delete, null, tint = AdminColors.statRed)
                        }
                    }
                }
            }
        }
    }
    if (showAddDialog) AddBookDialog(onDismiss = { showAddDialog = false }, onConfirm = { onAdd(it); showAddDialog = false })
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onConfirm: (Map<String, Any>) -> Unit) {
    var title by remember { mutableStateOf("") }; var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }; var description by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }; var pageCount by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("") }; var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = { Text("添加书籍", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("书名") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("作者") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("分类") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("简介") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = coverUrl, onValueChange = { coverUrl = it }, label = { Text("封面URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pageCount, onValueChange = { pageCount = it }, label = { Text("页数") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = rating, onValueChange = { rating = it }, label = { Text("评分") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("标签(逗号分隔)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onConfirm(mapOf("title" to title, "author" to author, "category" to category, "description" to description, "coverUrl" to coverUrl, "pageCount" to (pageCount.toIntOrNull() ?: 0), "rating" to (rating.toDoubleOrNull() ?: 0.0), "tags" to tags))
            }, enabled = title.isNotBlank() && author.isNotBlank(), shape = RoundedCornerShape(10.dp)) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ──────────────────── Config ────────────────────
@Composable
private fun ConfigTab(configs: List<Map<String, Any>>, loading: Boolean, onSave: (String, String) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("系统配置", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
        }

        if (configs.isEmpty()) { item { AdminEmpty("暂无配置项", Icons.Outlined.Settings) } }

        items(configs) { config ->
            val key = config["configKey"]?.toString() ?: return@items
            val value = config["configValue"]?.toString() ?: ""
            val description = config["description"]?.toString() ?: ""
            var editValue by remember(key) { mutableStateOf(value) }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ToggleOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(key, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    }
                    if (description.isNotBlank()) Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = editValue, onValueChange = { editValue = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = false, maxLines = 4,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(8.dp)
                    )
                    Button(onClick = { onSave(key, editValue) }, modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statBlue)
                    ) { Text("保存", color = Color.White, fontSize = 12.sp) }
                }
            }
        }

        item { Spacer(Modifier.height(4.dp)); Text("快速添加", fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PresetChip("app.announcement", "公告", onSave)
                PresetChip("app.maintenance", "维护模式", onSave)
                PresetChip("app.about", "关于信息", onSave)
            }
        }
    }
}

@Composable
private fun PresetChip(key: String, label: String, onSave: (String, String) -> Unit) {
    AssistChip(
        onClick = { onSave(key, "") },
        label = { Text("+ $label", fontSize = 11.sp) },
        shape = RoundedCornerShape(8.dp)
    )
}

// ──────────────────── Shared empty state ────────────────────
@Composable
private fun AdminEmpty(message: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(56.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 14.sp)
        }
    }
}
