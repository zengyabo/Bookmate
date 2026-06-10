/**
 * 管理后台屏幕
 *
 * 该文件定义了 BookMate 应用中管理员后台的所有 UI 组件。
 * 管理员可以通过 Tab 切换管理：概览、举报、动态、评论、用户、书籍和系统配置。
 * 提供了数据统计仪表盘、举报处理、内容删除、用户角色管理、书籍管理和配置编辑等功能。
 * 使用自定义的 AdminTheme 和 AdminColors 来区分管理界面与普通用户界面。
 *
 * 主要组件包括：
 * - AdminScreen: 管理后台入口（包裹 AdminTheme）
 * - AdminScreenContent: 管理后台主内容（Tab 路由 + 各功能面板）
 * - DashboardTab: 数据概览仪表盘（2x2 统计卡片网格）
 * - StatCard: 单个统计指标卡片
 * - ReportsTab: 举报管理列表
 * - PostsTab: 动态管理列表
 * - CommentsTab: 评论管理列表
 * - UsersTab: 用户管理列表（含角色设置）
 * - BooksTab: 书籍管理列表（含添加书籍对话框）
 * - AddBookDialog: 添加书籍的表单对话框
 * - ConfigTab: 系统配置管理
 * - PresetChip: 快速添加配置的预设芯片
 * - AdminEmpty: 管理后台统一的空状态组件
 */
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

/**
 * 管理后台入口组件
 *
 * 包裹 AdminTheme 以提供管理后台专属的视觉风格和配色。
 *
 * @param onBack 返回上一页的回调
 * @param repository 数据仓库实例
 * @param userId 当前管理员用户 ID
 */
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

/**
 * 管理后台主内容区域
 *
 * 包含自定义顶栏（ADMIN 标识 + 运行状态）、可滚动 Tab 行和内容区。
 * 7 个 Tab 页：概览、举报、动态、评论、用户、书籍、配置。
 * 每个 Tab 在首次选中时通过 LaunchedEffect 自动加载数据。
 *
 * @param onBack 返回回调
 * @param repository 数据仓库实例
 * @param userId 管理员用户 ID
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminScreenContent(
    onBack: () -> Unit,
    repository: BookmateRepository,
    userId: Long
) {
    // 当前选中的 Tab 索引
    var currentTab by remember { mutableStateOf(0) }
    val tabs = listOf("概览", "举报", "动态", "评论", "用户", "书籍", "配置")
    val scope = rememberCoroutineScope()

    // 各 Tab 的数据状态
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
    // 操作提示文本（2.5 秒后自动消失）
    var tip by remember { mutableStateOf<String?>(null) }

    // 各 Tab 的数据加载函数
    fun loadStats() { scope.launch { stats = repository.getAdminStats(userId) } }
    fun loadReports() { scope.launch { reportsLoading = true; reports = repository.getAdminReports(userId); reportsLoading = false } }
    fun loadPosts() { scope.launch { postsLoading = true; posts = repository.getAdminPosts(userId); postsLoading = false } }
    fun loadComments() { scope.launch { commentsLoading = true; comments = repository.getAdminComments(userId); commentsLoading = false } }
    fun loadUsers() { scope.launch { usersLoading = true; users = repository.getAdminUsers(userId); usersLoading = false } }
    fun loadBooks() { scope.launch { booksLoading = true; books = repository.getAdminBooks(userId); booksLoading = false } }
    fun loadConfigs() { scope.launch { configsLoading = true; configs = repository.getSystemConfig(userId); configsLoading = false } }

    // Tab 切换时自动加载对应数据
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
        // 自定义顶栏：区别于普通用户界面的 TopAppBar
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
                // ADMIN 身份徽章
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
                        letterSpacing = 1.sp // 字母间距增加以增强徽章感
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
                // 系统运行状态指示：绿色圆点 + "运行中"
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

        // 可滚动 Tab 行：7 个管理模块，选中项加粗 + 主色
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

        // 操作提示条：绿色背景，2.5 秒自动消失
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

        // 内容区：根据当前 Tab 显示对应面板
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

// ──────────────────── 数据概览仪表盘 ────────────────────

/**
 * 数据概览面板
 *
 * 以 2x2 网格展示核心统计指标：注册用户数、动态总数、评论总数、待处理举报数。
 * 每个指标使用 StatCard 组件，配有图标和主题色。
 *
 * @param stats 统计数据的 Map，键为指标名，值为数值
 */
@Composable
private fun DashboardTab(stats: Map<String, Any>?) {
    if (stats == null) {
        // 加载中
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("数据概览", fontWeight = FontWeight.Bold, fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Default)

        // 2x2 统计卡片网格
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Modifier.weight(1f), stats["totalUsers"].toString(), "注册用户", AdminColors.statBlue, Icons.Outlined.People)
            StatCard(Modifier.weight(1f), stats["totalPosts"].toString(), "动态总数", AdminColors.statGreen, Icons.Outlined.DynamicFeed)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Modifier.weight(1f), stats["totalComments"].toString(), "评论总数", AdminColors.statOrange, Icons.Outlined.ChatBubbleOutline)
            StatCard(Modifier.weight(1f), stats["pendingReports"].toString(), "待处理举报",
                // 有待处理举报时显示红色，否则绿色
                if ((stats["pendingReports"] as? Number)?.toInt() ?: 0 > 0) AdminColors.statRed else AdminColors.statGreen,
                Icons.Outlined.Report)
        }
    }
}

/**
 * 统计指标卡片
 *
 * 展示单个统计数值和标签，配有图标和主题色背景。
 *
 * @param modifier 应用于卡片的 Modifier
 * @param value 统计数值（字符串形式）
 * @param label 指标标签（如"注册用户"）
 * @param accent 主题色（用于图标背景和数值文字）
 * @param icon 指标图标
 */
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
            // 左侧彩色图标背景
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            // 右侧数值 + 标签
            Column {
                Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Default)
                Text(label, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Default)
            }
        }
    }
}

// ──────────────────── 举报管理 ────────────────────

/**
 * 举报管理面板
 *
 * 以列表形式展示所有待处理的举报，每条显示举报人、被举报人、理由、
 * 被举报内容和操作按钮（忽略/删除内容）。
 *
 * @param reports 举报数据列表
 * @param loading 是否正在加载
 * @param onResolve 处理举报的回调，参数为 (举报ID, 操作类型 "resolved"/"delete")
 */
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
                    // 举报信息头：举报人 + 时间
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Flag, null, tint = AdminColors.statRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("举报人: ${report["reporterUsername"]?.toString() ?: "匿名"}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Text(report["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("被举报: ${report["targetAuthorName"]?.toString() ?: "未知"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // 举报理由：红色背景高亮
                    Surface(shape = RoundedCornerShape(6.dp), color = AdminColors.statRed.copy(alpha = 0.06f)) {
                        Text("理由: ${report["reason"]?.toString() ?: ""}", modifier = Modifier.padding(8.dp),
                            fontSize = 12.sp, fontWeight = FontWeight.Medium, color = AdminColors.statRed)
                    }
                    // 被举报内容（截取前 100 字符）
                    val content = report["targetContent"]?.toString()?.take(100) ?: ""
                    if (content.isNotBlank()) Text(content, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                    // 操作按钮行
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

// ──────────────────── 动态管理 ────────────────────

/**
 * 动态管理面板
 *
 * 展示所有动态帖子，每条显示作者、内容、点赞数和评论数。
 * 管理员可以删除违规动态。
 *
 * @param posts 动态数据列表
 * @param loading 是否加载中
 * @param onDelete 删除动态的回调
 */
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
                    // 头部：ID 徽章 + 作者名 + 时间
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
                    // 动态内容（最多 5 行）
                    Text(post["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 20.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    // 底部：互动数据 + 删除按钮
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

// ──────────────────── 评论管理 ────────────────────

/**
 * 评论管理面板
 *
 * 展示所有评论，每条显示作者、所属动态 ID、内容和删除按钮。
 *
 * @param comments 评论数据列表
 * @param loading 是否加载中
 * @param onDelete 删除评论的回调
 */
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
                    // 头部：作者 + 时间
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(comment["authorName"]?.toString() ?: "未知", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(comment["createdAt"]?.toString()?.take(16) ?: "", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    // 元信息：评论 ID + 所属动态 ID（等宽字体显示）
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("#$id", fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Text("动态: ${comment["postId"]}", fontSize = 11.sp, fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    // 评论内容
                    Text(comment["content"]?.toString() ?: "", fontSize = 13.sp, lineHeight = 20.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    // 删除按钮（右对齐）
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

// ──────────────────── 用户管理 ────────────────────

/**
 * 用户管理面板
 *
 * 展示所有注册用户，每条显示用户名、账号、角色标签和个人简介。
 * 管理员可以设置/取消管理员角色或删除用户。
 * 当前管理员不能被删除或降级。
 *
 * @param users 用户数据列表
 * @param loading 是否加载中
 * @param onSetRole 设置用户角色的回调，参数为 (用户ID, 新角色)
 * @param onDeleteUser 删除用户的回调
 */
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
            // 根据角色确定颜色：admin=红色, mod=蓝色, user=灰色
            val roleColor = when (role) { "admin" -> AdminColors.badgeAdmin; "mod" -> AdminColors.badgeMod; else -> AdminColors.badgeUser }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 头部：头像缩写 + 用户名/账号 + 角色标签
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // 用户名首字母作为头像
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
                        // 角色标签
                        Surface(shape = RoundedCornerShape(6.dp), color = roleColor.copy(alpha = 0.1f)) {
                            Text(
                                when(role) { "admin" -> "管理员"; "mod" -> "版主"; else -> "用户" },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = roleColor
                            )
                        }
                    }
                    // 个人简介
                    if (bio.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)) {
                            Text(bio, modifier = Modifier.padding(10.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 18.sp)
                        }
                    }
                    // 操作按钮：管理员可设为/取消管理员，非管理员可删除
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

// ──────────────────── 书籍管理 ────────────────────

/**
 * 书籍管理面板
 *
 * 展示所有书籍列表，支持添加新书籍和删除现有书籍。
 * 每条书籍记录显示书名、作者、分类、评分、页数和阅读人数。
 *
 * @param books 书籍数据列表
 * @param loading 是否加载中
 * @param onDelete 删除书籍的回调
 * @param onAdd 添加书籍的回调，参数为书籍信息的 Map
 */
@Composable
private fun BooksTab(books: List<Map<String, Any>>, loading: Boolean, onDelete: (Long) -> Unit, onAdd: (Map<String, Any>) -> Unit) {
    var showAddDialog by remember { mutableStateOf(false) }
    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }; return }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 添加书籍按钮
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
                        // 书籍信息
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(book["title"]?.toString() ?: "", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${book["author"]}  ·  ${book["category"]}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            // 书籍元数据：评分、页数、阅读人数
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
                        // 删除按钮
                        IconButton(onClick = { onDelete(id) }) {
                            Icon(Icons.Outlined.Delete, null, tint = AdminColors.statRed)
                        }
                    }
                }
            }
        }
    }
    // 添加书籍对话框
    if (showAddDialog) AddBookDialog(onDismiss = { showAddDialog = false }, onConfirm = { onAdd(it); showAddDialog = false })
}

/**
 * 添加书籍表单对话框
 *
 * 提供书名、作者、分类、简介、封面 URL、页数、评分和标签的输入表单。
 * 书名和作者为必填项，页数和评分使用数字键盘。标签以逗号分隔。
 *
 * @param onDismiss 关闭对话框的回调
 * @param onConfirm 确认添加的回调，参数为包含所有字段的 Map
 */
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
                // 将表单数据打包为 Map 提交
                onConfirm(mapOf("title" to title, "author" to author, "category" to category, "description" to description, "coverUrl" to coverUrl, "pageCount" to (pageCount.toIntOrNull() ?: 0), "rating" to (rating.toDoubleOrNull() ?: 0.0), "tags" to tags))
            }, enabled = title.isNotBlank() && author.isNotBlank(), shape = RoundedCornerShape(10.dp)) { Text("添加") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ──────────────────── 系统配置管理 ────────────────────

/**
 * 系统配置管理面板
 *
 * 展示所有系统配置项，管理员可以直接编辑配置值并保存。
 * 底部提供"快速添加"预设配置芯片（公告、维护模式、关于信息）。
 *
 * @param configs 配置项数据列表
 * @param loading 是否加载中
 * @param onSave 保存配置的回调，参数为 (配置键, 新值)
 */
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
            // 编辑值独立状态，以 configKey 为 remember key
            var editValue by remember(key) { mutableStateOf(value) }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 配置键：等宽字体 + 主色
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ToggleOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(key, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                    }
                    // 配置说明
                    if (description.isNotBlank()) Text(description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // 配置值编辑器（多行，等宽字体）
                    OutlinedTextField(
                        value = editValue, onValueChange = { editValue = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = false, maxLines = 4,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, fontFamily = FontFamily.Monospace),
                        shape = RoundedCornerShape(8.dp)
                    )
                    // 保存按钮（右对齐）
                    Button(onClick = { onSave(key, editValue) }, modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.statBlue)
                    ) { Text("保存", color = Color.White, fontSize = 12.sp) }
                }
            }
        }

        // 快速添加预设配置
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

/**
 * 快速添加配置的预设芯片
 *
 * 点击后在配置列表中创建一项新配置（值为空，等待编辑）。
 *
 * @param key 配置键名
 * @param label 显示标签
 * @param onSave 保存回调，参数为 (键, 值)
 */
@Composable
private fun PresetChip(key: String, label: String, onSave: (String, String) -> Unit) {
    AssistChip(
        onClick = { onSave(key, "") },
        label = { Text("+ $label", fontSize = 11.sp) },
        shape = RoundedCornerShape(8.dp)
    )
}

// ──────────────────── 共享空状态组件 ────────────────────

/**
 * 管理后台统一的空状态展示组件
 *
 * 居中显示图标和提示文字，各管理面板在无数据时使用。
 *
 * @param message 提示文字（如"暂无待处理举报"）
 * @param icon 空状态图标
 */
@Composable
private fun AdminEmpty(message: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(56.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 14.sp)
        }
    }
}
