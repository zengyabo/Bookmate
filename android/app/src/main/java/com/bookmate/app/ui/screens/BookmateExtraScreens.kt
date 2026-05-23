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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.Image
import android.graphics.BitmapFactory
import android.util.Base64
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    loading: Boolean,
    message: String?,
    captcha: com.bookmate.app.data.model.CaptchaChallengeDto?,
    captchaLoading: Boolean,
    captchaError: String?,
    onRefreshCaptcha: () -> Unit,
    onSubmit: (username: String, account: String, newPassword: String, captchaId: String, captchaToken: String, captchaCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    AuthCardScreen(
        title = "重置密码",
        subtitle = "需要验证用户名和账号一致才能重置密码",
        action = "立即重置",
        onBack = onBack,
        fields = listOf("用户名", "账号", "新密码"),
        loading = loading,
        message = message,
        captcha = captcha,
        captchaLoading = captchaLoading,
        captchaError = captchaError,
        onRefreshCaptcha = onRefreshCaptcha,
        onSubmit = { values, captchaId, captchaToken, captchaCode ->
            onSubmit(values.getOrNull(0).orEmpty(), values.getOrNull(1).orEmpty(), values.getOrNull(2).orEmpty(), captchaId, captchaToken, captchaCode)
        }
    )
}

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    loading: Boolean,
    message: String?,
    captcha: com.bookmate.app.data.model.CaptchaChallengeDto?,
    captchaLoading: Boolean,
    captchaError: String?,
    onRefreshCaptcha: () -> Unit,
    onSubmit: (username: String, account: String, password: String, captchaId: String, captchaToken: String, captchaCode: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val validationErrorState = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    
    AuthCardScreen(
        title = "开启阅读之旅",
        subtitle = "加入书友会，与千万书友共同探索文学之美",
        action = "立即注册",
        onBack = onBack,
        fields = listOf("用户名", "账号", "密码", "确认密码"),
        loading = loading,
        message = validationErrorState.value ?: message,
        captcha = captcha,
        captchaLoading = captchaLoading,
        captchaError = captchaError,
        onRefreshCaptcha = onRefreshCaptcha,
        onSubmit = { values, captchaId, captchaToken, captchaCode ->
            validationErrorState.value = null
            val username = values.getOrNull(0).orEmpty()
            val account = values.getOrNull(1).orEmpty()
            val password = values.getOrNull(2).orEmpty()
            val confirmPassword = values.getOrNull(3).orEmpty()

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
            
            onSubmit(username, account, password, captchaId, captchaToken, captchaCode)
        }
    )
}

@Composable
private fun AuthCardScreen(
    title: String,
    subtitle: String,
    action: String,
    onBack: () -> Unit,
    fields: List<String>,
    loading: Boolean,
    message: String?,
    captcha: com.bookmate.app.data.model.CaptchaChallengeDto?,
    captchaLoading: Boolean,
    captchaError: String?,
    onRefreshCaptcha: () -> Unit,
    onSubmit: (List<String>, String, String, String) -> Unit
) {
    val values = fields.map { androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") } }
    val captchaCode = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val captchaId = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(captcha?.captchaId.orEmpty()) }
    val captchaToken = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(captcha?.captchaToken.orEmpty()) }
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

        Text(
            title,
            fontFamily = FontFamily.Serif,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                fields.forEachIndexed { idx, f ->
                    val isPassword = f.contains("密码")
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

                LaunchedEffect(captcha?.captchaId) {
                    captchaId.value = captcha?.captchaId.orEmpty()
                    captchaToken.value = captcha?.captchaToken.orEmpty()
                    captchaCode.value = ""
                }

                if (captcha != null) {
                    SliderCaptcha(
                        captcha = captcha,
                        captchaCode = captchaCode.value,
                        onCaptchaCodeChange = { captchaCode.value = it },
                        onRefreshCaptcha = onRefreshCaptcha,
                        captchaLoading = captchaLoading,
                        captchaError = captchaError,
                        onCaptchaVerified = { offset ->
                            captchaId.value = captcha.captchaId
                            captchaToken.value = captcha.captchaToken
                            captchaCode.value = offset.toInt().toString()
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                } else if (captchaLoading) {
                    Text("验证码加载中...", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    TextButton(onClick = onRefreshCaptcha) { Text("点击加载验证码") }
                }

                if (!message.isNullOrBlank()) {
                    Text(message, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                }

                Button(
                    onClick = { onSubmit(values.map { it.value.trim() }, captchaId.value, captchaToken.value, captchaCode.value.trim()) },
                    enabled = !loading && captchaId.value.isNotBlank() && captchaToken.value.isNotBlank() && captchaCode.value.isNotBlank(),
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

                TextButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("返回登录", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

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
    val postsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.PostDto>()) {
        value = loadUserPosts()
    }
    val posts = androidx.compose.runtime.remember(postsState.value) { postsState.value.toMutableList() }
    val editingIndex = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val editingText = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    val tip = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    fun beginEdit(index: Int) {
        if (index in posts.indices) {
            editingIndex.value = index
            editingText.value = posts[index].content
        }
    }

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
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        TopAppBar(
            title = { Text("我的发布", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 22.sp) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMini(posts.size.toString(), "总发布")
            StatMini(posts.sumOf { it.likes }.toString(), "收获赞")
        }

        tip.value?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }

        if (posts.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.DynamicFeed, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("还没有发布任何内容", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }
        } else {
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

@Composable
private fun PostImageCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
            Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant))
            ActionRow(onDelete = onDelete, onEdit = onEdit)
        }
    }
}

@Composable
private fun PostQuoteCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 24.sp, fontStyle = FontStyle.Italic, fontSize = 20.sp)
            ActionRow(onDelete = onDelete, onEdit = onEdit)
        }
    }
}

@Composable
private fun PostTextCard(content: String, createdAt: String, onDelete: () -> Unit, onEdit: () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(createdAt, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
            Text(content, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
            ActionRow(onDelete = onDelete, onEdit = onEdit)
        }
    }
}

@Composable
private fun ActionRow(onDelete: () -> Unit, onEdit: () -> Unit) {
    Row {
        TextButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, null); Spacer(Modifier.width(4.dp)); Text("编辑") }
        TextButton(onClick = onDelete) { Icon(Icons.Outlined.Delete, null); Spacer(Modifier.width(4.dp)); Text("删除", color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    loadItems: suspend () -> List<com.bookmate.app.data.model.FavoriteItemDto>,
    onDelete: suspend (Long) -> Boolean,
    onEdit: suspend (Long, String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val itemsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.FavoriteItemDto>()) {
        value = loadItems()
    }
    val items = androidx.compose.runtime.remember(itemsState.value) { itemsState.value.toMutableList() }
    ProfileSubScreen(
        title = "我的收藏",
        entries = items.map { it.id to ("${it.note}：《${it.title}》") },
        onBack = onBack,
        onDelete = { id -> onDelete(id) },
        onEdit = { id, title, extra -> onEdit(id, title, extra) },
        statTotalLabel = "总收藏",
        statTotalValue = items.size.toString(),
        statSecondaryLabel = "本周新增",
        statSecondaryValue = items.take(7).size.toString()
    )
}

@Composable
fun ReadingHistoryScreen(
    onBack: () -> Unit,
    loadItems: suspend () -> List<com.bookmate.app.data.model.ReadingHistoryDto>,
    onDelete: suspend (Long) -> Boolean,
    onEdit: suspend (Long, String, String) -> Boolean,
    modifier: Modifier = Modifier
) {
    val itemsState = androidx.compose.runtime.produceState(initialValue = emptyList<com.bookmate.app.data.model.ReadingHistoryDto>()) {
        value = loadItems()
    }
    val items = androidx.compose.runtime.remember(itemsState.value) { itemsState.value.toMutableList() }
    ProfileSubScreen(
        title = "阅读历史",
        entries = items.map { it.id to "《${it.title}》· ${it.progress}" },
        onBack = onBack,
        onDelete = { id -> onDelete(id) },
        onEdit = { id, title, extra -> onEdit(id, title, extra) },
        statTotalLabel = "历史记录",
        statTotalValue = items.size.toString(),
        statSecondaryLabel = "近7天阅读",
        statSecondaryValue = items.take(7).size.toString()
    )
}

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
        TopAppBar(
            title = {
                Text(
                    title,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp
                )
            },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatMini(statTotalValue, statTotalLabel, Modifier.weight(1f))
            StatMini(statSecondaryValue, statSecondaryLabel, Modifier.weight(1f))
        }

        tip.value?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }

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

@Composable
fun SliderCaptcha(
    captcha: com.bookmate.app.data.model.CaptchaChallengeDto,
    captchaCode: String,
    onCaptchaCodeChange: (String) -> Unit,
    onRefreshCaptcha: () -> Unit,
    captchaLoading: Boolean,
    captchaError: String?,
    onCaptchaVerified: (Float) -> Unit
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val serverProgress = remember(captcha.captchaId) { androidx.compose.runtime.mutableStateOf(0f) }
    val verified = remember(captcha.captchaId) { androidx.compose.runtime.mutableStateOf(false) }
    val maxOffset = (captcha.backgroundWidth - captcha.sliderSize).toFloat() // 268 in server px
    val displayProgress = if (maxOffset <= 0f) 0f else (serverProgress.value / maxOffset).coerceIn(0f, 1f)
    var trackWidthPx by remember(captcha.captchaId) { androidx.compose.runtime.mutableStateOf(1f) }
    // Scale: how many display pixels equal one server pixel
    val scale = if (trackWidthPx > 1f) trackWidthPx / captcha.backgroundWidth.toFloat() else 1f
    val thumbOffsetPx = serverProgress.value * scale

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("滑块验证码", style = MaterialTheme.typography.labelMedium)
                TextButton(onClick = {
                    serverProgress.value = 0f
                    verified.value = false
                    onCaptchaCodeChange("")
                    onRefreshCaptcha()
                }, enabled = !captchaLoading) { Text("刷新") }
            }
            if (captchaLoading) {
                Text("验证码加载中...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            captchaError?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(captcha.backgroundHeight.dp * 0.75f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                val bgBitmap = remember(captcha.backgroundBase64) { decodeBase64Bitmap(captcha.backgroundBase64) }
                if (bgBitmap != null) {
                    Image(bitmap = bgBitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth)
                }
                if (captcha.sliderBase64.isNotBlank()) {
                    val sliderBitmap = remember(captcha.sliderBase64) { decodeBase64Bitmap(captcha.sliderBase64) }
                    if (sliderBitmap != null) {
                        val sliderImgWidthPx = captcha.sliderSize * scale
                        val sliderImgX = captcha.sliderX * scale
                        val sliderImgY = captcha.sliderY * scale
                        Image(
                            bitmap = sliderBitmap,
                            contentDescription = null,
                            modifier = Modifier
                                .offset { androidx.compose.ui.unit.IntOffset(sliderImgX.toInt(), sliderImgY.toInt()) }
                                .size(with(density) { sliderImgWidthPx.toDp() })
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .onSizeChanged { size -> trackWidthPx = size.width.toFloat() }
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)), RoundedCornerShape(999.dp))
                        .pointerInput(captcha.captchaId) {
                            detectDragGestures(
                                onDragStart = { verified.value = false },
                                onDragEnd = {
                                    if (kotlin.math.abs(serverProgress.value - captcha.sliderX.toFloat()) <= 6f) {
                                        verified.value = true
                                        val code = serverProgress.value.coerceIn(0f, maxOffset).toInt()
                                        onCaptchaCodeChange(code.toString())
                                        onCaptchaVerified(serverProgress.value.coerceIn(0f, maxOffset))
                                    } else {
                                        serverProgress.value = 0f
                                        onCaptchaCodeChange("")
                                    }
                                }
                            ) { change, dragAmount ->
                                if (verified.value) return@detectDragGestures
                                change.consume()
                                val deltaServer = dragAmount.x / scale
                                val next = (serverProgress.value + deltaServer).coerceIn(0f, maxOffset)
                                serverProgress.value = next
                                onCaptchaCodeChange(next.toInt().toString())
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(
                        Modifier
                            .offset { androidx.compose.ui.unit.IntOffset(thumbOffsetPx.toInt(), 0) }
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (verified.value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.ArrowForward, null, tint = if (verified.value) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text(
                        if (verified.value) "验证成功" else "按住拖动滑块完成验证",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { displayProgress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun decodeBase64Bitmap(base64: String): ImageBitmap? {
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
private fun StatMini(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontFamily = FontFamily.Serif, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

data class ShelfBookRef(val display: String, val title: String, val bookId: Long)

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
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("取消") }
            Text("发布动态", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    if (isUploading.value) {
                        postedMessage.value = "图片正在上传，请稍候..."
                        return@Button
                    }
                    val text = content.value.trim()
                    if (text.isNotBlank()) {
                        val finalContent = if (uploadedUrl.value != null) {
                            "$text\n\n![图片](${uploadedUrl.value})"
                        } else text
                        val bookId = linkedBook.value?.bookId
                        onPublish(finalContent, bookId)
                        postedMessage.value = "已提交发布"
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

        OutlinedTextField(
            value = content.value,
            onValueChange = { content.value = it },
            modifier = Modifier.fillMaxWidth().height(210.dp),
            placeholder = { Text("分享你对这本书的见解，或者此时此刻的读书心情...") }
        )

        postedMessage.value?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
        }

        // Image preview card
        if (pickedImageUri.value != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            AssistChip(onClick = {
                pickerLauncher.launch("image/*")
            }, label = { Text("添加图片") }, leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, null) })
            AssistChip(onClick = {
                if (shelfBooks.isEmpty()) {
                    postedMessage.value = "书架为空，请先添加书籍"
                } else {
                    showBookChooser.value = true
                }
            }, label = { Text("关联书籍") }, leadingIcon = { Icon(Icons.AutoMirrored.Outlined.MenuBook, null) })
        }

        // Book chooser dialog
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

        // Linked book card
        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(linkedBook.value?.display ?: "未关联书籍", fontWeight = FontWeight.SemiBold)
                    Text(linkedBook.value?.title ?: "点击上方“关联书籍”选择书架中的书", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable {
                    if (shelfBooks.isNotEmpty()) showBookChooser.value = true
                })
            }
        }
    }
}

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

    androidx.compose.runtime.LaunchedEffect(currentTab.value) {
        if (repository != null) {
            categoryLoading.value = true
            when (currentTab.value) {
                "推荐" -> {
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
        TopAppBar(
            title = { Text("社区", fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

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

        if (categoryLoading.value) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.primary)
        }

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
                                    Text(post.content.take(120), color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 22.sp)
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
                    ReviewBody()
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
                                    Text(post.content.take(100), fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                                    Text("${post.likes} 人点赞 · ${post.comments} 条评论", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    FeaturedBody()
                }
            }
            else -> RecommendBody(
                aiContent = aiRecommendation.value,
                onOpenList = { tip.value = "正在加载推荐..." }
            )
        }
    }
}

@Composable
private fun RecommendBody(aiContent: String? = null, onOpenList: () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("AI 深度解析 · 晨间灵感", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
            if (aiContent != null) {
                Text(aiContent.take(30), fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text(aiContent.take(100), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text("AI 正在为你分析阅读偏好...", fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp)
                Text("基于你的阅读历史，生成个性化推荐书单", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpenList, shape = RoundedCornerShape(999.dp)) { Text("查看完整书单") }
        }
    }
}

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineDownloadsScreen(
    downloadManager: com.bookmate.app.data.repo.DownloadManager,
    shelf: List<com.bookmate.app.data.model.BookshelfItemDto>,
    onBack: () -> Unit,
    onOpenReader: (com.bookmate.app.data.model.BookshelfItemDto) -> Unit,
    onDeleteBook: (Long) -> Unit = {}
) {
    val downloadedBooks = remember(shelf) {
        shelf.filter { downloadManager.isBookDownloaded(it.bookId) }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("离线下载") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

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
                        "在书籍详情页点击“离线下载”即可缓存到本地",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(downloadedBooks) { book ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenReader(book) },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                            TextButton(onClick = { onOpenReader(book) }) {
                                Text("继续阅读")
                            }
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
