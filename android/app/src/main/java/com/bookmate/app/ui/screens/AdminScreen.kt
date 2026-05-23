package com.bookmate.app.ui.screens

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    onBack: () -> Unit,
    repository: BookmateRepository,
    userId: Long
) {
    var currentTab by remember { mutableStateOf(0) }
    val tabs = listOf("概览", "举报", "动态", "评论", "用户", "书籍", "配置")
    val scope = rememberCoroutineScope()

    // Stats
    var stats by remember { mutableStateOf<Map<String, Any>?>(null) }
    // Reports
    var reports by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var reportsLoading by remember { mutableStateOf(false) }
    // Posts
    var posts by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var postsLoading by remember { mutableStateOf(false) }
    // Comments
    var comments by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var commentsLoading by remember { mutableStateOf(false) }
    // Users
    var users by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var usersLoading by remember { mutableStateOf(false) }
    // Books
    var books by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var booksLoading by remember { mutableStateOf(false) }
    // System Config
    var configs by remember { mutableStateOf<List<Map<String, Any>>>(emptyList()) }
    var configsLoading by remember { mutableStateOf(false) }

    var tip by remember { mutableStateOf<String?>(null) }

    fun loadStats() {
        scope.launch { stats = repository.getAdminStats(userId) }
    }
    fun loadReports() {
        scope.launch { reportsLoading = true; reports = repository.getAdminReports(userId); reportsLoading = false }
    }
    fun loadPosts() {
        scope.launch { postsLoading = true; posts = repository.getAdminPosts(userId); postsLoading = false }
    }
    fun loadComments() {
        scope.launch { commentsLoading = true; comments = repository.getAdminComments(userId); commentsLoading = false }
    }
    fun loadUsers() {
        scope.launch { usersLoading = true; users = repository.getAdminUsers(userId); usersLoading = false }
    }
    fun loadBooks() {
        scope.launch { booksLoading = true; books = repository.getAdminBooks(userId); booksLoading = false }
    }
    fun loadConfigs() {
        scope.launch { configsLoading = true; configs = repository.getSystemConfig(userId); configsLoading = false }
    }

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

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("管理后台", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        ScrollableTabRow(selectedTabIndex = currentTab, edgePadding = 16.dp) {
            tabs.forEachIndexed { idx, name ->
                Tab(selected = currentTab == idx, onClick = { currentTab = idx }, text = { Text(name) })
            }
        }

        tip?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }

        when (currentTab) {
            0 -> DashboardTab(stats)
            1 -> ReportsTab(reports, reportsLoading, onResolve = { reportId, action ->
                scope.launch {
                    val ok = repository.resolveReport(reportId, userId, action)
                    tip = if (ok) "处理成功" else "处理失败"
                    loadReports(); loadStats()
                }
            })
            2 -> PostsTab(posts, postsLoading, onDelete = { postId ->
                scope.launch {
                    val ok = repository.deletePostAdmin(postId, userId)
                    tip = if (ok) "动态已删除" else "删除失败"
                    loadPosts(); loadStats()
                }
            })
            3 -> CommentsTab(comments, commentsLoading, onDelete = { commentId ->
                scope.launch {
                    val ok = repository.deleteCommentAdmin(commentId, userId)
                    tip = if (ok) "评论已删除" else "删除失败"
                    loadComments(); loadStats()
                }
            })
            4 -> UsersTab(users, usersLoading, onSetRole = { id, role ->
                scope.launch {
                    val ok = repository.setUserRole(id, userId, role)
                    tip = if (ok) "角色已更新" else "更新失败"
                    loadUsers()
                }
            }, onDeleteUser = { id ->
                scope.launch {
                    val ok = repository.deleteUserAdmin(id, userId)
                    tip = if (ok) "用户已删除" else "删除失败"
                    loadUsers(); loadStats()
                }
            })
            5 -> BooksTab(books, booksLoading, onDelete = { bookId ->
                scope.launch {
                    val ok = repository.deleteBookAdmin(bookId, userId)
                    tip = if (ok) "书籍已删除" else "删除失败"
                    loadBooks()
                }
            }, onAdd = { body ->
                scope.launch {
                    val result = repository.addBookAdmin(userId, body)
                    tip = if (result != null) "书籍已添加" else "添加失败"
                    loadBooks()
                }
            })
            6 -> ConfigTab(configs, configsLoading, onSave = { key, value ->
                scope.launch {
                    val result = repository.updateSystemConfig(key, userId, value)
                    tip = if (result != null) "配置已更新" else "更新失败"
                    loadConfigs()
                }
            })
        }
    }
}

// ==================== Dashboard ====================
@Composable
private fun DashboardTab(stats: Map<String, Any>?) {
    if (stats == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("数据概览", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Modifier.weight(1f), stats["totalUsers"].toString(), "注册用户", Icons.Outlined.Person)
            StatCard(Modifier.weight(1f), stats["totalPosts"].toString(), "动态总数", Icons.Outlined.DynamicFeed)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard(Modifier.weight(1f), stats["totalComments"].toString(), "评论总数", Icons.Outlined.ChatBubbleOutline)
            StatCard(Modifier.weight(1f), stats["pendingReports"].toString(), "待处理举报", Icons.Outlined.Report)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatCard(modifier: Modifier, value: String, label: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ==================== Reports ====================
@Composable
private fun ReportsTab(reports: List<Map<String, Any>>, loading: Boolean, onResolve: (Long, String) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (reports.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("暂无待处理举报", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(reports) { report ->
            val id = (report["id"] as? Number)?.toLong() ?: return@items
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("举报人: ${report["reporterUsername"]?.toString() ?: "匿名"}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                        Text(report["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    Text("被举报用户: ${report["targetAuthorName"]?.toString() ?: "未知"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("理由: ${report["reason"]?.toString() ?: ""}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    val targetContent = report["targetContent"]?.toString()?.take(100) ?: ""
                    if (targetContent.isNotBlank()) Text("内容: $targetContent", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onResolve(id, "resolved") }, shape = RoundedCornerShape(8.dp)) { Text("忽略") }
                        Button(onClick = { onResolve(id, "delete") }, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("删除动态") }
                    }
                }
            }
        }
    }
}

// ==================== Posts ====================
@Composable
private fun PostsTab(posts: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (posts.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.DynamicFeed, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("暂无动态", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(posts) { post ->
            val id = (post["id"] as? Number)?.toLong() ?: return@items
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(post["authorName"]?.toString() ?: "未知", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text(post["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    Text("ID: $id", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Text(post["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 18.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Favorite, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(2.dp))
                            Text("${(post["likes"] as? Number)?.toInt() ?: 0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(2.dp))
                            Text("${(post["comments"] as? Number)?.toInt() ?: 0}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Button(onClick = { onDelete(id) }, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), modifier = Modifier.align(Alignment.End)) { Text("删除", fontSize = 12.sp) }
                }
            }
        }
    }
}

// ==================== Comments ====================
@Composable
private fun CommentsTab(comments: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    if (comments.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text("暂无评论", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(comments) { comment ->
            val id = (comment["id"] as? Number)?.toLong() ?: return@items
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(comment["authorName"]?.toString() ?: "未知", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Text(comment["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    Text("评论ID: $id | 动态ID: ${comment["postId"]}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    Text(comment["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 18.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    Button(onClick = { onDelete(id) }, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error), modifier = Modifier.align(Alignment.End)) { Text("删除", fontSize = 12.sp) }
                }
            }
        }
    }
}

// ==================== Users ====================
@Composable
private fun UsersTab(users: List<Map<String, Any>>, loading: Boolean, onSetRole: (Long, String) -> Unit, onDeleteUser: (Long) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(users) { user ->
            val id = (user["id"] as? Number)?.toLong() ?: return@items
            val username = user["username"]?.toString() ?: ""
            val account = user["account"]?.toString() ?: ""
            val role = user["role"]?.toString() ?: "user"
            val bio = user["bio"]?.toString() ?: ""
            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(username, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("账号: $account", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AssistChip(onClick = {}, label = { Text(if (role == "admin") "管理员" else "用户", fontSize = 11.sp) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = if (role == "admin") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer))
                    }
                    if (bio.isNotBlank()) Text(bio, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 16.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (role != "admin") TextButton(onClick = { onSetRole(id, "admin") }) { Text("设为管理员", fontSize = 12.sp) }
                        else TextButton(onClick = { onSetRole(id, "user") }) { Text("取消管理员", fontSize = 12.sp) }
                        if (role != "admin") TextButton(onClick = { onDeleteUser(id) }) { Text("删除用户", fontSize = 12.sp, color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

// ==================== Books ====================
@Composable
private fun BooksTab(books: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit, onAdd: (Map<String, Any>) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Button(onClick = { showAddDialog = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("添加书籍")
                }
            }
            if (books.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Outlined.LibraryBooks, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("暂无书籍", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            items(books) { book ->
                val id = (book["id"] as? Number)?.toLong() ?: return@items
                Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(book["title"]?.toString() ?: "", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(book["author"]?.toString() ?: "", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(book["category"]?.toString() ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                Text("评分: ${book["rating"]}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${book["pageCount"]}页", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${book["readerCount"]}人读过", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onDelete(id) }) {
                            Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) AddBookDialog(onDismiss = { showAddDialog = false }, onConfirm = { body -> onAdd(body); showAddDialog = false })
}

@Composable
private fun AddBookDialog(onDismiss: () -> Unit, onConfirm: (Map<String, Any>) -> Unit) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var pageCount by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加书籍") },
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
                val body = mapOf(
                    "title" to title, "author" to author, "category" to category,
                    "description" to description, "coverUrl" to coverUrl,
                    "pageCount" to (pageCount.toIntOrNull() ?: 0),
                    "rating" to (rating.toDoubleOrNull() ?: 0.0),
                    "tags" to tags
                )
                onConfirm(body)
            }, enabled = title.isNotBlank() && author.isNotBlank()) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ==================== System Config ====================
@Composable
private fun ConfigTab(configs: List<Map<String, Any>>, loading: Boolean, onSave: (String, String) -> Unit) {
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("系统配置", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }

        if (configs.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Settings, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("暂无配置项", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        items(configs) { config ->
            val key = config["configKey"]?.toString() ?: return@items
            val value = config["configValue"]?.toString() ?: ""
            val description = config["description"]?.toString() ?: ""
            var editValue by remember(key) { mutableStateOf(value) }

            Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(key, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                    if (description.isNotBlank()) Text(description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 4,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                    )
                    Button(onClick = { onSave(key, editValue) }, modifier = Modifier.align(Alignment.End), shape = RoundedCornerShape(8.dp)) { Text("保存") }
                }
            }
        }

        // Quick add preset configs
        item {
            Spacer(Modifier.height(8.dp))
            Text("快速添加预设配置", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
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
        label = { Text("+ $label", fontSize = 11.sp) }
    )
}
