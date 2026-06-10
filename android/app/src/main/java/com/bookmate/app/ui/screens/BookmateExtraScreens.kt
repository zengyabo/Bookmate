/**
 * BookMate 额外屏幕组件集合
 *
 * 该文件汇集了 BookMate 应用中多个独立的屏幕和辅助 UI 组件，
 * 包括认证相关的忘记密码和注册页面、通用的认证卡片、我的发布页面、
 * 收藏页、阅读历史页、创建帖子页、社区分类浏览页和离线下载页。
 *
 * 主要组件包括：
 * - ForgotPasswordScreen: 忘记密码/重置密码页面
 * - RegisterScreen: 注册页面（含客户端字段验证）
 * - AuthCardScreen: 通用认证表单卡片（私有组件）
 * - MyPostsScreen: 我的发布管理页面
 * - PostImageCard/PostQuoteCard/PostTextCard: 三种帖子卡片样式
 * - ActionRow: 编辑/删除操作按钮行
 * - FavoritesScreen: 我的收藏页面
 * - ReadingHistoryScreen: 阅读历史页面
 * - ProfileSubScreen: 个人资料子页面通用模板
 * - StatMini: 迷你统计卡片
 * - ShelfBookRef: 书架书籍引用数据模型
 * - CreatePostScreen: 创建帖子页面（支持图片上传、AI 润色、关联书籍）
 * - CommunityCategoryScreen: 社区分类浏览页（推荐/书评/精华三个 Tab）
 * - RecommendBody/ReviewBody/FeaturedBody: 社区各 Tab 的内容占位组件
 * - OfflineDownloadsScreen: 离线下载管理页面
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.launch

/**
 * 忘记密码/重置密码页面
 *
 * 封装了 AuthCardScreen 的重置密码表单，需要用户填写用户名、
 * 账号和新密码三项信息。验证通过后调用 onSubmit 回调。
 *
 * @param onBack 返回回调
 * @param loading 是否正在提交中（禁用按钮）
 * @param message 服务端返回的提示消息（如验证失败原因）
 * @param onSubmit 提交回调，参数依次为用户名、账号、新密码
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    loading: Boolean,
    message: String?,
    onSubmit: (username: String, account: String, newPassword: String) -> Unit,
    modifier: Modifier = Modifier
) {
    AuthCardScreen(
        title = "重置密码",
        subtitle = "需要验证用户名和账号一致才能重置密码",
        action = "立即重置",
        onBack = onBack,
        // 三个输入字段：用户名、账号、新密码
        fields = listOf("用户名", "账号", "新密码"),
        loading = loading,
        message = message,
        onSubmit = { values ->
            onSubmit(values.getOrNull(0).orEmpty(), values.getOrNull(1).orEmpty(), values.getOrNull(2).orEmpty())
        }
    )
}

/**
 * 用户注册页面
 *
 * 封装了 AuthCardScreen 的注册表单，包含 4 个字段（用户名、账号、密码、确认密码）。
 * 在客户端进行多级验证：用户名和账号非空、账号至少 3 字符、
 * 密码非空且至少 6 位、两次密码输入一致。验证失败时在当前页面
 * 显示错误提示而非调用后端。
 *
 * @param onBack 返回回调
 * @param loading 是否正在提交中
 * @param message 服务端返回的提示消息
 * @param onSubmit 提交回调，参数依次为用户名、账号、密码
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    loading: Boolean,
    message: String?,
    onSubmit: (username: String, account: String, password: String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 客户端验证错误提示状态
    val validationErrorState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    AuthCardScreen(
        title = "开启阅读之旅",
        subtitle = "加入书友会，与千万书友共同探索文学之美",
        action = "立即注册",
        onBack = onBack,
        // 四个输入字段：用户名、账号、密码、确认密码
        fields = listOf("用户名", "账号", "密码", "确认密码"),
        loading = loading,
        // 优先显示客户端验证错误，其次显示服务端消息
        message = validationErrorState.value ?: message,
        onSubmit = { values ->
            validationErrorState.value = null
            val username = values.getOrNull(0).orEmpty()
            val account = values.getOrNull(1).orEmpty()
            val password = values.getOrNull(2).orEmpty()
            val confirmPassword = values.getOrNull(3).orEmpty()

            // 客户端多级验证：逐字段检查，失败则设置错误状态并中断提交
            if (username.isBlank()) {
                validationErrorState.value = "请输入用户名"
                return@AuthCardScreen
            }
            if (account.isBlank()) {
                validationErrorState.value = "请输入账号"
                return@AuthCardScreen
            }
            if (account.trim().length < 3) {
                validationErrorState.value = "账号至少需要3个字符"
                return@AuthCardScreen
            }
            if (password.isBlank()) {
                validationErrorState.value = "请输入密码"
                return@AuthCardScreen
            }
            if (password.length < 6) {
                validationErrorState.value = "密码长度至少6位"
                return@AuthCardScreen
            }
            if (password != confirmPassword) {
                validationErrorState.value = "两次输入的密码不一致"
                return@AuthCardScreen
            }

            // 所有验证通过，调用后端提交
            onSubmit(username, account, password)
        }
    )
}

/**
 * 通用认证表单卡片（私有组件）
 *
 * 为登录、注册和忘记密码页面提供统一的表单 UI。
 * 包含标题、副标题、多个输入字段（密码字段自动应用 PasswordVisualTransformation）、
 * 渐变操作按钮和返回登录按钮。
 *
 * @param title 卡片标题（大号加粗文字）
 * @param subtitle 卡片副标题/说明文字
 * @param action 按钮上的操作文字（如"立即注册"、"立即重置"）
 * @param onBack 返回登录页面的回调
 * @param fields 表单字段标签列表，每个标签对应一个 OutlinedTextField
 * @param loading 是否正在加载（禁用提交按钮）
 * @param message 提示消息，非空时在按钮上方显示
 * @param onSubmit 提交回调，参数为所有字段的当前值列表
 */
@Composable
private fun AuthCardScreen(
    title: String,
    subtitle: String,
    action: String,
    onBack: () -> Unit,
    fields: List<String>,
    loading: Boolean,
    message: String?,
    onSubmit: (List<String>) -> Unit
) {
    // 为每个字段创建独立的状态变量
    val values = fields.map { androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") } }
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(20.dp))

        // 页面标题：大号加粗
        Text(
            title,
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        // 页面副标题：灰色说明文字
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)

        // 表单卡片：圆角 24dp，带边框和阴影
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 遍历字段生成输入框
                fields.forEachIndexed { idx, f ->
                    val isPassword = f.contains("密码")  // 密码类型字段应用 PasswordVisualTransformation
                    OutlinedTextField(
                        value = values[idx].value,
                        onValueChange = { values[idx].value = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(f) },
                        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.outline,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }

                // 提示消息（错误/状态提示）
                if (!message.isNullOrBlank()) {
                    Text(message, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }

                // 提交按钮：全圆角（药丸形），渐变背景
                Button(
                    onClick = { onSubmit(values.map { it.value.trim() }) },
                    enabled = !loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(action, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 返回登录按钮：左箭头 + 文字
                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("返回登录", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/**
 * 我的发布管理页面
 *
 * 展示当前用户发布的所有帖子，提供编辑（内联 AlertDialog）和删除功能。
 * 顶部展示两个统计卡片（总发布数、收获赞数），帖子列表使用三种交替样式
 * （PostImageCard、PostQuoteCard、PostTextCard）循环渲染以增加视觉多样性。
 *
 * @param onBack 返回回调
 * @param onEditPost 编辑帖子回调，参数为帖子 ID 和新内容
 * @param onDeletePost 删除帖子回调（挂起函数），参数为帖子 ID，返回是否成功
 * @param loadUserPosts 加载用户帖子的挂起函数
 * @param currentUserId 当前登录用户 ID（预留，用于权限判断）
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyPostsScreen(
    onBack: () -> Unit,
    onEditPost: (Long, String) -> Unit,
    onDeletePost: suspend (Long) -> Boolean,
    loadUserPosts: suspend () -> List<com.bookmate.app.data.model.PostDto>,
    currentUserId: Long = 0L,
    modifier: Modifier = Modifier
) {
    // 使用 produceState 异步加载帖子列表
    val postsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.PostDto>()) {
        value = loadUserPosts()
    }
    val posts = androidx.compose.runtime.remember(postsState.value) { postsState.value.toMutableList() }
    // 编辑状态：当前正在编辑的帖子索引
    val editingIndex = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val editingText = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    // 操作提示消息
    val tip = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    /** 开始编辑指定索引的帖子 */
    fun beginEdit(index: Int) {
        if (index in posts.indices) {
            editingIndex.value = index
            editingText.value = posts[index].content
        }
    }

    /** 保存编辑内容并提交 */
    fun saveEdit() {
        val idx = editingIndex.value ?: return
        if (idx in posts.indices) {
            val newText = editingText.value.trim()
            if (newText.isNotBlank()) {
                val post = posts[idx]
                scope.launch {
                    onEditPost(post.id, newText)
                    tip.value = "已更新"
                }
            }
        }
        editingIndex.value = null
    }

    // 编辑对话框：当 editingIndex 非空时弹出 AlertDialog
    editingIndex.value?.let {
        AlertDialog(
            onDismissRequest = { editingIndex.value = null },
            title = { Text("编辑发布") },
            text = {
                OutlinedTextField(
                    value = editingText.value,
                    onValueChange = { v -> editingText.value = v },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 5
                )
            },
            confirmButton = { TextButton(onClick = { saveEdit() }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { editingIndex.value = null }) { Text("取消") } }
        )
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("我的发布", fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 统计卡片行：总发布数 + 收获赞数
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 总发布数卡片（主色容器）
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(posts.size.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Default)
                    Text("总发布", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // 收获赞数卡片（次要色容器）：统计所有帖子的赞数之和
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(posts.sumOf { it.likes }.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Default)
                    Text("收获赞", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 操作提示消息
        tip.value?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 20.dp)) }

        // 空状态：无帖子时显示引导文字
        if (posts.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.DynamicFeed, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(56.dp))
                    Text("还没有发布任何内容\n去社区分享你的阅读见解吧", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), fontSize = 14.sp, lineHeight = 22.sp)
                }
            }
        } else {
            // 帖子列表：按索引 mod 3 交替使用三种卡片样式
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                posts.forEachIndexed { idx, post ->
                when (idx % 3) {
                    0 -> PostImageCard(post.content, post.createdAt, onDelete = {
                        scope.launch {
                            val ok = onDeletePost(post.id)
                            if (ok) {
                                posts.removeAt(idx)
                                tip.value = "删除成功"
                            } else {
                                tip.value = "删除失败"
                            }
                        }
                    }, onEdit = { beginEdit(idx) })
                    1 -> PostQuoteCard(post.content, post.createdAt, onDelete = {
                        scope.launch {
                            val ok = onDeletePost(post.id)
                            if (ok) {
                                posts.removeAt(idx)
                                tip.value = "删除成功"
                            } else {
                                tip.value = "删除失败"
                            }
                        }
                    }, onEdit = { beginEdit(idx) })
                    else -> PostTextCard(post.content, post.createdAt, onDelete = {
                        scope.launch {
                            val ok = onDeletePost(post.id)
                            if (ok) {
                                posts.removeAt(idx)
                                tip.value = "删除成功"
                            } else {
                                tip.value = "删除失败"
                            }
                        }
                    }, onEdit = { beginEdit(idx) })
                }
            }
            }
        }
    }
}

/**
 * 图片样式帖子卡片（私有组件）
 *
 * 用于 MyPostsScreen 中的第一种帖子展示样式。
 * 顶部显示图片图标和日期，正文区域下方有一个渐变背景的占位图片区域。
 *
 * @param content 帖子正文内容
 * @param createdAt 帖子创建时间（取前 10 字符显示）
 * @param onDelete 删除按钮点击回调
 * @param onEdit 编辑按钮点击回调
 */
@Composable
private fun PostImageCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // 头部行：图片图标 + 日期
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Image, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(createdAt.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontFamily = FontFamily.Default)
            }
            Spacer(Modifier.height(12.dp))
            // 帖子正文
            Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 26.sp, fontSize = 16.sp, fontFamily = FontFamily.Default, letterSpacing = 0.2.sp)
            Spacer(Modifier.height(10.dp))
            // 占位图片区域：渐变背景模拟配图
            Box(Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)).background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)))
            ))
            Spacer(Modifier.height(8.dp))
            ActionRow(onDelete, onEdit)
        }
    }
}

/**
 * 引用样式帖子卡片（私有组件）
 *
 * 用于 MyPostsScreen 中的第二种帖子展示样式。
 * 左侧有彩色竖条装饰，正文使用斜体大字号引用风��显示。
 *
 * @param content 帖子正文内容
 * @param createdAt 帖子创建时间
 * @param onDelete 删除按钮点击回调
 * @param onEdit 编辑按钮点击回调
 */
@Composable
private fun PostQuoteCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        // IntrinsicSize.Min 确保左侧彩色条与内容等高
        Row(Modifier.height(IntrinsicSize.Min)) {
            // 左侧彩色竖条装饰
            Box(Modifier.width(4.dp).fillMaxHeight().background(MaterialTheme.colorScheme.secondary))
            Column(Modifier.padding(16.dp)) {
                // 头部行：引用图标 + 日期
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FormatQuote, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(createdAt.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontFamily = FontFamily.Default)
                }
                Spacer(Modifier.height(10.dp))
                // 帖子正文：斜体大字号，轻字重
                Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 28.sp, fontStyle = FontStyle.Italic, fontSize = 20.sp, fontWeight = FontWeight.Light, fontFamily = FontFamily.Default, letterSpacing = 0.3.sp)
                Spacer(Modifier.height(8.dp))
                ActionRow(onDelete, onEdit)
            }
        }
    }
}

/**
 * 纯文本样式帖子卡片（私有组件）
 *
 * 用于 MyPostsScreen 中的第三种帖子展示样式。
 * 顶部圆形图标背景 + 日期，正文为纯文本。
 *
 * @param content 帖子正文内容
 * @param createdAt 帖子创建时间
 * @param onDelete 删除按钮点击回调
 * @param onEdit 编辑按钮点击回调
 */
@Composable
private fun PostTextCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // 头部行：文章图标（圆形背景）+ 日期
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiaryContainer), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Outlined.Article, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(createdAt.take(10), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontFamily = FontFamily.Default)
            }
            Spacer(Modifier.height(12.dp))
            // 帖子正文
            Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 26.sp, fontSize = 16.sp, fontFamily = FontFamily.Default, letterSpacing = 0.2.sp)
            Spacer(Modifier.height(8.dp))
            ActionRow(onDelete, onEdit)
        }
    }
}

/**
 * 通用操作按钮行（私有组件）
 *
 * 包含"编辑"和"删除"两个 TextButton，分别对应编辑和删除操作。
 * 删除按钮文字使用 error 颜色以警示用户。
 *
 * @param onDelete 删除按钮点击回调
 * @param onEdit 编辑按钮点击回调
 */
@Composable
private fun ActionRow(onDelete: () -> Unit, onEdit: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onEdit) {
            Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("编辑", fontSize = 13.sp)
        }
        TextButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("删除", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
        }
    }
}

/**
 * 我的收藏页面
 *
 * 使用 ProfileSubScreen 通用模板展示用户的收藏内容列表。
 * 每条收藏显示格式为"备注：《书名》"，支持编辑和删除操作。
 *
 * @param onBack 返回回调
 * @param loadItems 加载收藏列表的挂起函数
 * @param onDelete 删除收藏的回调，返回是否成功
 * @param onEdit 编辑收藏的回调，参数为 ID、新备注、新书名
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    loadItems: suspend () -> List<com.bookmate.app.data.model.FavoriteItemDto>,
    onDelete: suspend (Long) -> Boolean,
    onEdit: suspend (Long, String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    // 异步加载收藏数据
    val itemsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.FavoriteItemDto>()) {
        value = loadItems()
    }
    val items = androidx.compose.runtime.remember(itemsState.value) { itemsState.value.toMutableList() }
    ProfileSubScreen(
        title = "我的收藏",
        // 格式化收藏项为 "备注：《书名》" 格式
        entries = items.map { it.id to ("${it.note}：《${it.title}》") },
        onBack = onBack,
        onDelete = { id -> onDelete(id) },
        onEdit = { id, title, extra -> onEdit(id, title, extra) },
        statTotalLabel = "总收藏",
        statTotalValue = items.size.toString(),
        statSecondaryLabel = "本周新增",
        statSecondaryValue = items.take(7).size.toString()  // 取前 7 条作为本周新增
    )
}

/**
 * 阅读历史页面
 *
 * 展示用户的阅读历史记录列表，每条记录显示书名（加书名号）和阅读进度。
 * 支持内联编辑（AlertDialog 修改书名和进度）和删除操作。
 * 顶部统计卡片显示总记录数和近 7 天阅读数。
 *
 * @param onBack 返回回调
 * @param loadItems 加载阅读历史列表的挂起函数
 * @param onDelete 删除阅读记录的回调
 * @param onEdit 编辑阅读记录的回调，参数为 ID、新书名、新进度
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingHistoryScreen(
    onBack: () -> Unit,
    loadItems: suspend () -> List<com.bookmate.app.data.model.ReadingHistoryDto>,
    onDelete: suspend (Long) -> Boolean,
    onEdit: suspend (Long, String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    // 异步加载阅读历史数据
    val itemsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.ReadingHistoryDto>()) {
        value = loadItems()
    }
    val items = remember { androidx.compose.runtime.mutableStateListOf<com.bookmate.app.data.model.ReadingHistoryDto>() }
    // 数据变化时同步到可变更列表
    LaunchedEffect(itemsState.value) {
        items.clear()
        items.addAll(itemsState.value)
    }
    val scope = rememberCoroutineScope()
    val tip = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    // 编辑状态：选中的项索引和原数据
    val editing = remember { androidx.compose.runtime.mutableStateOf<Pair<Int, com.bookmate.app.data.model.ReadingHistoryDto>?>(null) }
    val editTitle = remember { androidx.compose.runtime.mutableStateOf("") }
    val editProgress = remember { androidx.compose.runtime.mutableStateOf("") }

    // 编辑对话框
    editing.value?.let { (_, item) ->
        AlertDialog(
            onDismissRequest = { editing.value = null },
            title = { Text("编辑阅读记录") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle.value,
                        onValueChange = { editTitle.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("书名") }
                    )
                    OutlinedTextField(
                        value = editProgress.value,
                        onValueChange = { editProgress.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("进度") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val newTitle = editTitle.value.trim()
                    val newProgress = editProgress.value.trim()
                    if (newTitle.isNotBlank()) {
                        scope.launch {
                            val ok = onEdit(item.id, newTitle, newProgress.ifBlank { item.progress })
                            if (ok) tip.value = "已更新" else tip.value = "更新失败"
                        }
                    }
                    editing.value = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing.value = null }) { Text("取消") } }
        )
    }

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("阅读历史", fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 统计卡片行：历史记录总数 + 近 7 天阅读数
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(items.size.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Default)
                    Text("历史记录", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val weekly = items.take(7).size
                    Text(weekly.toString(), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, fontFamily = FontFamily.Default)
                    Text("近7天阅读", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 操作提示消息
        tip.value?.let {
            Text(it, modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }

        // 空状态：无阅读记录
        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(56.dp))
                    Text("还没有阅读记录\n开始阅读后会自动记录", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), fontSize = 14.sp, lineHeight = 22.sp)
                }
            }
        } else {
            // 阅读历史列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items.size) { idx ->
                    val item = items[idx]
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            // 头部行：书本图标 + 书名（需添加"《》"） + 进度
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text("《${item.title}》", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.progress, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                                    }
                                }
                                Text(
                                    "阅读记录",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    fontFamily = FontFamily.Default
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            // 操作按钮行：编辑 + 删除
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    editing.value = idx to item
                                    editTitle.value = item.title
                                    editProgress.value = item.progress
                                }) {
                                    Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("编辑", fontSize = 13.sp)
                                }
                                TextButton(onClick = {
                                    scope.launch {
                                        val ok = onDelete(item.id)
                                        if (ok) {
                                            items.removeAt(idx)
                                            tip.value = "删除成功"
                                        } else {
                                            tip.value = "删除失败"
                                        }
                                    }
                                }) {
                                    Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("删除", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 个人资料子页面通用模板（私有组件）
 *
 * 为收藏页、阅读历史页等提供统一布局模板。
 * 包含顶部导航栏、两个迷你统计卡片、条目列表（每项支持编辑和删除）。
 * 编辑通过 AlertDialog 弹窗实现，字段标签根据 title 动态调整。
 *
 * @param title 页面标题
 * @param entries 条目列表，每项为 (ID, 显示文本) 的 Pair
 * @param onBack 返回回调
 * @param onDelete 删除回调（挂起函数），返回是否成功
 * @param onEdit 编辑回调（挂起函数），参数为 ID、标题、附加信息
 * @param statTotalLabel 第一个统计卡片的标签
 * @param statTotalValue 第一个统计卡片的值
 * @param statSecondaryLabel 第二个统计卡片的标签
 * @param statSecondaryValue 第二个统计卡片的值
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSubScreen(
    title: String,
    entries: List<Pair<Long, String>>,
    onBack: () -> Unit,
    onDelete: suspend (Long) -> Boolean,
    onEdit: suspend (Long, String, String) -> Boolean,
    statTotalLabel: String,
    statTotalValue: String,
    statSecondaryLabel: String,
    statSecondaryValue: String
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val localEntries = androidx.compose.runtime.remember(entries) { entries.toMutableList() }
    val tip = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val editing = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Pair<Int, Pair<Long, String>>?>(null) }
    val editTitle = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val editExtra = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }

    /**
     * 解析条目显示文本为标题和附加信息两部分
     *
     * 支持两种格式：
     * - "备注：《书名》" 格式：拆分为书名和备注
     * - "《书名》· 进度" 格式：拆分为书名和进度
     */
    fun parseEntry(value: String): Pair<String, String> {
        return if (value.contains("：《") && value.endsWith("》")) {
            val note = value.substringBefore("：《")
            val title = value.substringAfter("：《").removeSuffix("》")
            title to note
        } else if (value.contains(" · ")) {
            val title = value.substringAfter("《").substringBefore("》")
            val progress = value.substringAfter(" · ")
            title to progress
        } else {
            value to ""
        }
    }

    // 编辑对话框
    editing.value?.let { editingState ->
        AlertDialog(
            onDismissRequest = { editing.value = null },
            title = { Text("编辑") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = editTitle.value,
                        onValueChange = { editTitle.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("标题") }
                    )
                    OutlinedTextField(
                        value = editExtra.value,
                        onValueChange = { editExtra.value = it },
                        modifier = Modifier.fillMaxWidth(),
                        // 根据页面标题动态设置字段标签
                        label = { Text(if (title == "我的收藏") "备注" else "进度") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val titleValue = editTitle.value.trim()
                    val extraValue = editExtra.value.trim()
                    if (titleValue.isNotBlank()) {
                        val idx = editingState.first
                        if (idx in localEntries.indices) {
                            val id = localEntries[idx].first
                            scope.launch {
                                val ok = onEdit(id, titleValue, extraValue)
                                if (ok) {
                                    // 更新本地条目的显示文本
                                    localEntries[idx] = if (title == "我的收藏") {
                                        id to "${extraValue.ifBlank { "收藏" }}：《${titleValue}》"
                                    } else {
                                        id to "《${titleValue}》· ${extraValue.ifBlank { "已读" }}"
                                    }
                                    tip.value = "已更新"
                                } else {
                                    tip.value = "更新失败"
                                }
                            }
                        }
                    }
                    editing.value = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing.value = null }) { Text("取消") } }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 顶部导航栏
        TopAppBar(
            title = {
                Text(
                    title,
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp
                )
            },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        // 统计卡片行
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMini(statTotalValue, statTotalLabel, Modifier.weight(1f))
            StatMini(statSecondaryValue, statSecondaryLabel, Modifier.weight(1f))
        }

        tip.value?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }

        // 条目列表：每项显示"收藏于近期"标签、斜体内容、编辑/删除按钮
        localEntries.forEachIndexed { idx, entry ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("收藏于近期", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    Text(entry.second, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp, fontStyle = FontStyle.Italic)
                    Row {
                        TextButton(onClick = {
                            editing.value = idx to entry
                            val parsed = parseEntry(entry.second)
                            editTitle.value = parsed.first
                            editExtra.value = parsed.second
                        }) {
                            Icon(Icons.Outlined.Edit, null)
                            Spacer(Modifier.width(4.dp))
                            Text("编辑")
                        }
                        TextButton(onClick = {
                            scope.launch {
                                val ok = onDelete(entry.first)
                                if (ok) {
                                    localEntries.remove(entry)
                                    tip.value = "删除成功"
                                } else {
                                    tip.value = "删除失败"
                                }
                            }
                        }) {
                            Icon(Icons.Outlined.Delete, null)
                            Spacer(Modifier.width(4.dp))
                            Text("删除", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 迷你统计卡片（私有组件）
 *
 * 用于 ProfileSubScreen 顶部展示两个并排的小型统计指标。
 *
 * @param value 统计数据值（字符串）
 * @param label 统计数据标签
 * @param modifier 应用于卡片的 Modifier
 */
@Composable
private fun StatMini(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontFamily = FontFamily.Default, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * 书架书籍引用数据模型
 *
 * 用于 CreatePostScreen 中关联书籍功能的轻量数据模型。
 *
 * @param display 显示给用户的书籍描述字符串（如"《三体》—— 刘慈欣"）
 * @param title 书籍标题（用于拼接 #关联书籍 标签）
 * @param bookId 书籍在数据库中的唯一 ID
 */
data class ShelfBookRef(val display: String, val title: String, val bookId: Long)

/**
 * 创建帖子页面
 *
 * 完整的发帖表单，支持以下功能：
 * - 文本输入（OutlinedTextField，210dp 高度）
 * - 图片上传（通过 ContentResolver 读取、Base64 编码后上传）
 * - AI 润色（调用 onAiPolish 优化文本内容）
 * - 关联书籍（从书架列表中选择，自动添加 #关联书籍 标签）
 * - 图片预览卡片（可移除）
 * - 关联书籍选择对话框（AlertDialog，列表选择 + 取消关联）
 *
 * @param onBack 返回/取消回调
 * @param onPublish 发布回调，参数为最终内容和关联书籍 ID（可为 null）
 * @param onUploadImage 图片上传回调，参数为文件名、MIME 类型、Base64 数据、结果回调
 * @param onAiPolish AI 润色回调，参数为原始文本和结果回调
 * @param shelfBooks 用户书架中的书籍列表，用于关联书籍功能
 * @param modifier 应用于根布局的 Modifier
 */
@Composable
fun CreatePostScreen(
    onBack: () -> Unit,
    onPublish: (String, Long?) -> Unit,
    onUploadImage: (fileName: String, mimeType: String, base64Data: String, onResult: (String?) -> Unit) -> Unit,
    onAiPolish: (String, (String?) -> Unit) -> Unit,
    shelfBooks: List<ShelfBookRef> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val content = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val postedMessage = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val pickedImageUri = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val uploadedUrl = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val linkedBook = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<ShelfBookRef?>(null) }
    val showBookChooser = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val isUploading = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    // 图片选择器启动器：通过 GetContent 协议选择任意图片
    val pickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedImageUri.value = uri.toString()
            runCatching {
                val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                val ext = when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    else -> "jpg"
                }
                val fileName = "upload_${System.currentTimeMillis()}.$ext"
                // 读取图片字节并 Base64 编码
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
                if (bytes.isNotEmpty()) {
                    val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                    isUploading.value = true
                    postedMessage.value = "图片上传中..."
                    onUploadImage(fileName, mime, b64) { url ->
                        uploadedUrl.value = url
                        isUploading.value = false
                        postedMessage.value = if (url.isNullOrBlank()) "上传失败" else "上传成功"
                    }
                } else {
                    postedMessage.value = "图片读取失败"
                }
            }.onFailure {
                postedMessage.value = "图片读取失败"
            }
        } else {
            postedMessage.value = "未选择图片"
        }
    }
    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部操作行：取消按钮 + 标题 + 发布按钮
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("取消") }
            Text("发布动态", fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold)
            // 发布按钮：渐变背景，上传中时显示"上传中..."并禁用
            Button(
                onClick = {
                    if (isUploading.value) {
                        postedMessage.value = "图片正在上传，请稍候..."
                        return@Button
                    }
                    val text = content.value.trim()
                    if (text.isNotBlank()) {
                        // 如果有上传图片 URL，将 Markdown 图片语法追加到文本末尾
                        val finalContent = if (uploadedUrl.value != null) {
                            "$text\n\n![图片](${uploadedUrl.value})"
                        } else text
                        val bookId = linkedBook.value?.bookId
                        onPublish(finalContent, bookId)
                        postedMessage.value = "已提交发布"
                        // 重置所有表单状态
                        content.value = ""
                        uploadedUrl.value = null
                        pickedImageUri.value = null
                        linkedBook.value = null
                        isUploading.value = false
                    }
                },
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                ),
                enabled = !isUploading.value,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    Modifier
                        .background(
                            Brush.horizontalGradient(
                                // 水平渐变按钮背景
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary
                                )
                            ),
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        if (isUploading.value) "上传中..." else "发布",
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // 文本输入区：占位文字引导用户输入
        OutlinedTextField(
            value = content.value,
            onValueChange = { content.value = it },
            modifier = Modifier.fillMaxWidth().height(210.dp),
            placeholder = { Text("分享你对这本书的见解，或者此时此刻的读书心情...") }
        )

        // 状态提示消息
        postedMessage.value?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }

        // 图片预览卡片：当选中图片 URI 非空时显示
        if (pickedImageUri.value != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 图片预览（使用 AsyncImage 加载本地 URI）
                    coil.compose.AsyncImage(
                        model = pickedImageUri.value,
                        contentDescription = "预览",
                        modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(10.dp)),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (uploadedUrl.value != null) "图片已上传" else "图片上传中...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        // 移除按钮：清除图片 URI 和上传 URL
                        TextButton(onClick = {
                            pickedImageUri.value = null
                            uploadedUrl.value = null
                            isUploading.value = false
                        }) {
                            Text("移除", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 功能操作栏：AI 润色、添加图片、关联书籍
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // AI 润色按钮
            AssistChip(onClick = {
                val raw = content.value.trim()
                if (raw.isBlank()) {
                    postedMessage.value = "请先输入内容"
                } else {
                    postedMessage.value = "AI 润色中..."
                    onAiPolish(raw) { polished ->
                        if (polished.isNullOrBlank()) {
                            postedMessage.value = "AI 润色失败，请稍后重试"
                        } else {
                            content.value = polished
                            postedMessage.value = "AI 润色完成"
                        }
                    }
                }
            }, label = { Text("AI 润色") }, leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) })
            // 添加图片按钮：启动图片选择器
            AssistChip(onClick = {
                pickerLauncher.launch("image/*")
            }, label = { Text("添加图片") }, leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, null) })
            // 关联书籍按钮
            AssistChip(onClick = {
                if (shelfBooks.isEmpty()) {
                    postedMessage.value = "书架为空，请先添加书籍"
                } else {
                    showBookChooser.value = true
                }
            }, label = { Text("关联书籍") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) })
        }

        // 关联书籍选择对话框：列出书架中所有书籍供选择
        if (showBookChooser.value) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showBookChooser.value = false },
                title = { Text("选择关联书籍") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        shelfBooks.forEach { book ->
                            val isSelected = linkedBook.value == book
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    linkedBook.value = book
                                    // 在正文末尾自动添加 #关联书籍 标签
                                    val suffix = "\n\n#关联书籍 ${book.display}"
                                    if (!content.value.contains("#关联书籍")) {
                                        content.value = (content.value + suffix).trim()
                                    } else {
                                        content.value = content.value.replace(Regex("#关联书籍.*"), suffix)
                                    }
                                    postedMessage.value = "已关联：${book.display}"
                                    showBookChooser.value = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    Text(book.display, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                    if (isSelected) {
                                        Spacer(Modifier.weight(1f))
                                        Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                        // 取消关联按钮：仅当已有关联书籍时显示
                        if (linkedBook.value != null) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = {
                                linkedBook.value = null
                                content.value = content.value.replace(Regex("#关联书籍.*"), "").trim()
                                postedMessage.value = "已取消关联"
                                showBookChooser.value = false
                            }) {
                                Text("取消关联", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showBookChooser.value = false }) { Text("确定") }
                }
            )
        }

        // 关联书籍信息卡片：显示当前关联状态
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(linkedBook.value?.display ?: "未关联书籍", fontWeight = FontWeight.SemiBold)
                    Text(linkedBook.value?.title ?: "点击上方「关联书籍」选择书架中的书", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable {
                    if (shelfBooks.isNotEmpty()) showBookChooser.value = true
                })
            }
        }
    }
}

/**
 * 社区分类浏览页面
 *
 * 展示社区内容的三个 Tab：推荐（AI 驱动的推荐书单）、书评（最新书评帖子）、
 * 精华（高赞帖子）。每个 Tab 通过 AssistChip 切换，内容通过 repository 获取。
 *
 * @param title 初始选中的 Tab 标题（"推荐"、"书评"或"精华"）
 * @param onBack 返回回调
 * @param repository 数据仓库实例（用于获取帖子和 AI 推荐内容）
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityCategoryScreen(
    title: String,
    onBack: () -> Unit,
    repository: com.bookmate.app.data.repo.BookmateRepository? = null,
    modifier: Modifier = Modifier
) {
    val currentTab = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(title) }
    val tip = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val categoryPosts = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<List<com.bookmate.app.data.model.PostDto>>(emptyList()) }
    val categoryLoading = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val aiRecommendation = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }

    // Tab 切换时加载对应数据
    androidx.compose.runtime.LaunchedEffect(currentTab.value) {
        if (repository != null) {
            categoryLoading.value = true
            when (currentTab.value) {
                "推荐" -> {
                    // AI 推荐内容仅加载一次（缓存逻辑）
                    if (aiRecommendation.value == null) {
                        val result = repository.chat("请为社区推荐热门书评和精选内容，用一句话概括", emptyList())
                        aiRecommendation.value = result
                    }
                }
                "书评" -> {
                    val page = repository.getPostsPage(0, 10)
                    categoryPosts.value = page?.items ?: emptyList()
                }
                "精华" -> {
                    // 精华 Tab：获取帖子并按赞数过滤（>10 赞视为精华）
                    val page = repository.getPostsPage(0, 20)
                    categoryPosts.value = page?.items?.filter { it.likes > 10 } ?: emptyList()
                }
            }
            categoryLoading.value = false
        }
    }

    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("社区", fontFamily = FontFamily.Default, fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        // Tab 筛选芯片行：推荐/书评/精华，选中时高亮为主色
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("推荐", "书评", "精华").forEach {
                val active = it == currentTab.value
                AssistChip(
                    onClick = { currentTab.value = it },
                    label = { Text(it, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        labelColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        tip.value?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }

        // 加载指示器
        if (categoryLoading.value) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.primary)
        }

        // 根据当前 Tab 渲染不同内容
        when (currentTab.value) {
            "推荐" -> RecommendBody(
                aiContent = aiRecommendation.value,
                onOpenList = {
                    scope.launch {
                        if (repository != null) {
                            val detail = repository.chat("请生成一份详细的推荐书单，包含5本书", emptyList())
                            tip.value = detail?.take(200) ?: "推荐加载中，请稍后"
                        }
                    }
                }
            )
            "书评" -> {
                val posts = categoryPosts.value
                if (posts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        posts.forEach { post ->
                            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.13f))) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(post.authorName ?: "书友", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    // 仅显示前 120 字符预览
                                    Text(post.content.take(120), color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
                                    // 互动数据行：点赞数 + 评论数
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.FavoriteBorder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Text("${post.likes}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(12.dp))
                                        Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Text("${post.comments}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    ReviewBody()  // 无帖时显示空状态
                }
            }
            "精华" -> {
                val posts = categoryPosts.value
                if (posts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        posts.forEach { post ->
                            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.13f))) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(post.authorName ?: "精选作者", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    // 显示前 100 字符预览，大号半粗体
                                    Text(post.content.take(100), fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                                    Text("${post.likes} 人点赞 · ${post.comments} 条评论", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    FeaturedBody()  // 无帖时显示空状态
                }
            }
            else -> RecommendBody(
                aiContent = aiRecommendation.value,
                onOpenList = { tip.value = "正在加载推荐..." }
            )
        }
    }
}

/**
 * 推荐 Tab 内容区域（私有组件）
 *
 * 显示 AI 驱动的社区推荐内容。当有 AI 内容时显示摘要和"查看完整书单"按钮，
 * 无内容时显示加载中的占位文字。
 *
 * @param aiContent AI 生成的内容（可为 null）
 * @param onOpenList 点击"查看完整书单"的回调
 */
@Composable
private fun RecommendBody(aiContent: String? = null, onOpenList: () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI 深度解析 · 晨间灵感", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            if (aiContent != null) {
                // 显示 AI 内容的前 30 字符作为标题，前 100 字符作为描述
                Text(aiContent.take(30), fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text(aiContent.take(100), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                // AI 内容加载中的占位文字
                Text("AI 正在为你分析阅读偏好...", fontFamily = FontFamily.Default, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text("基于你的阅读历史，生成个性化推荐书单", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpenList, shape = RoundedCornerShape(999.dp)) { Text("查看完整书单") }
        }
    }
}

/**
 * 书评 Tab 空状态组件（私有组件）
 *
 * 当书评列表中无内容时显示的占位引导界面。
 */
@Composable
private fun ReviewBody() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.RateReview,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "暂无书评",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "成为第一个分享阅读见解的人",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
    }
}

/**
 * 精华 Tab 空状态组件（私有组件）
 *
 * 当精华列表中无内容时显示的占位引导界面。
 */
@Composable
private fun FeaturedBody() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "暂无精华内容",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "高赞内容将在此展示",
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                fontSize = 12.sp
            )
        }
    }
}

/**
 * 离线下载管理页面
 *
 * 展示用户已离线下载到本地的书籍列表。每本书显示图标、书名、阅读进度，
 * 并提供"继续阅读"和"删除离线"两个操作按钮。
 * 空状态时提示用户通过书籍详情页的"离线下载"功能缓存书籍。
 *
 * @param downloadManager 离线下载管理器，用于检查每本书的下载状态
 * @param shelf 用户书架中的书籍列表
 * @param onBack 返回回调
 * @param onOpenReader 打开阅读器的回调，参数为要打开的书籍
 * @param onDeleteBook 删除离线书籍的回调，参数为书籍 ID
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineDownloadsScreen(
    downloadManager: com.bookmate.app.data.repo.DownloadManager,
    shelf: List<com.bookmate.app.data.model.BookshelfItemDto>,
    onBack: () -> Unit,
    onOpenReader: (com.bookmate.app.data.model.BookshelfItemDto) -> Unit,
    onDeleteBook: (Long) -> Unit = {}
) {
    // 过滤书架中已下载的书籍
    val downloadedBooks = remember(shelf) {
        shelf.filter { downloadManager.isBookDownloaded(it.bookId) }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部导航栏
        TopAppBar(
            title = { Text("离线下载") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 空状态：无离线书籍时显示引导提示
        if (downloadedBooks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.Download,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("暂无离线书籍", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "在书籍详情页点击「离线下载」即可缓存到本地",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            // 离线书籍列表
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloadedBooks) { book ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenReader(book) },  // 点击整张卡片也可打开阅读器
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 已下载状态图标（主色对勾）
                            Icon(
                                Icons.Outlined.DownloadDone,
                                null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(Modifier.weight(1f)) {
                                Text(book.title, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "进度 ${book.progress}%",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            // 继续阅读按钮
                            TextButton(onClick = { onOpenReader(book) }) {
                                Text("继续阅读")
                            }
                            // 删除离线缓存按钮（error 色图标）
                            IconButton(onClick = { onDeleteBook(book.bookId) }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    "删除离线",
                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
