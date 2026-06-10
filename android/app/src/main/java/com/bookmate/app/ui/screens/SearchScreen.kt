/**
 * SearchScreen.kt — BookMate 搜索页面
 *
 * 本文件实现了应用内搜索功能的完整 UI，支持跨类型（书籍/帖子/用户）
 * 的全文搜索。页面包含搜索历史、热门搜索推荐和分类结果展示。
 *
 * 页面状态转换：
 * 1. 初始状态：显示搜索历史 + 热门搜索标签
 * 2. 搜索中：显示加载指示器
 * 3. 搜索完成（有结果）：显示分类标签页 + 结果列表
 * 4. 搜索完成（无结果）：显示"未找到相关内容"空状态
 *
 * 设计理念：
 * - 搜索栏集成在 TopAppBar 中，即点即搜
 * - 支持键盘 IME Action 直接触发搜索（不需要额外按钮）
 * - 搜索历史可引导用户快速重复之前的搜索
 * - 热门搜索使用 FlowRow 流式布局，自动换行
 * - 搜索结果按"全部/书籍/帖子/用户"四个标签页分类
 * - "全部"标签页下按类型分组展示（分组标题 + 最多显示部分结果）
 */

package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.data.model.PostDto
import com.bookmate.app.data.model.UserDto
import com.bookmate.app.ui.viewmodel.SearchTab

/**
 * 搜索页面主组件
 *
 * 实现跨类型的搜索功能 UI，包含搜索历史、热门推荐和分类结果展示。
 * 支持书籍、帖子和用户三种搜索类型的切换。
 *
 * @param onBack          返回上一页的回调
 * @param onSearch        执行搜索的回调，传入搜索关键词
 * @param bookResults     书籍搜索结果列表
 * @param postResults     帖子搜索结果列表
 * @param userResults     用户搜索结果列表
 * @param activeTab       当前激活的搜索标签页（全部/书籍/帖子/用户）
 * @param onTabChange     切换标签页的回调
 * @param loading         是否正在搜索中
 * @param onBookClick     点击某本搜索结果书籍的回调
 * @param onPostClick     点击某条搜索结果帖子的回调
 * @param onUserClick     点击某个搜索结果用户的回调
 * @param searchHistory   搜索历史关键词列表
 * @param onSaveHistory   保存搜索关键词到历史的回调
 * @param onClearHistory  清空搜索历史的回调
 * @param hotSearches     热门搜索关键词列表
 * @param modifier        可选的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    bookResults: List<BookDto>,
    postResults: List<PostDto>,
    userResults: List<UserDto>,
    activeTab: SearchTab,
    onTabChange: (SearchTab) -> Unit,
    loading: Boolean,
    onBookClick: (BookDto) -> Unit,
    onPostClick: (PostDto) -> Unit = {},
    onUserClick: (UserDto) -> Unit = {},
    searchHistory: List<String>,
    onSaveHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    hotSearches: List<String> = emptyList(),
    modifier: Modifier = Modifier
) {
    var query by remember { mutableStateOf("") }          // 搜索输入框文本
    var showHistory by remember { mutableStateOf(true) }  // 是否显示搜索历史区域（搜索完成后隐藏）

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // ── 搜索栏（置于 TopAppBar 中） ──
        TopAppBar(
            title = {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        showHistory = it.isBlank()  // 输入清空时自动回到历史页
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("搜索书籍、帖子、用户", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingIcon = {
                        // 输入非空时显示搜索和清除图标
                        if (query.isNotBlank()) {
                            Row {
                                IconButton(onClick = {
                                    onSaveHistory(query)
                                    onSearch(query)
                                    showHistory = false
                                }) {
                                    Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Outlined.Clear, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            // 键盘搜索键直接触发搜索
                            if (query.isNotBlank()) {
                                onSaveHistory(query)
                                onSearch(query)
                                showHistory = false
                            }
                        }
                    )
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        if (loading) {
            // ── 搜索加载中 ──
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (showHistory) {
            // ── 搜索历史 + 热门搜索 ──
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 搜索历史区域（仅在有历史记录时显示）
                if (searchHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("搜索历史", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TextButton(onClick = onClearHistory) {
                                Text("清空", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    // 历史记录条目：点击直接发起搜索
                    items(searchHistory) { history ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    query = history
                                    onSearch(history)
                                    showHistory = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(history, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // 热门搜索区域
                if (hotSearches.isNotEmpty()) {
                    item {
                        Text("热门搜索", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    item {
                        // 使用 FlowRow 实现流式换行布局
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            hotSearches.forEach { hot ->
                                AssistChip(
                                    onClick = {
                                        query = hot
                                        onSaveHistory(hot)
                                        onSearch(hot)
                                        showHistory = false
                                    },
                                    label = { Text(hot) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // ── 搜索结果区域 ──
            val hasAnyResults = bookResults.isNotEmpty() || postResults.isNotEmpty() || userResults.isNotEmpty()

            if (!hasAnyResults) {
                // 无结果空状态
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("未找到相关内容", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text("试试其他关键词", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // ── 分类标签页（可滚动） ──
                    // 选中标签字重加粗、颜色变为主色
                    ScrollableTabRow(
                        selectedTabIndex = activeTab.ordinal,
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary,
                        edgePadding = 16.dp,
                        divider = {}  // 不显示底部分割线
                    ) {
                        val tabLabels = listOf("全部", "书籍", "帖子", "用户")
                        tabLabels.forEachIndexed { index, label ->
                            Tab(
                                selected = activeTab.ordinal == index,
                                onClick = { onTabChange(SearchTab.entries[index]) },
                                text = {
                                    Text(
                                        label,
                                        fontWeight = if (activeTab.ordinal == index) FontWeight.Bold else FontWeight.Normal,
                                        color = if (activeTab.ordinal == index) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }
                    }

                    // ── 搜索结果列表 ──
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 书籍结果
                        if (activeTab == SearchTab.ALL || activeTab == SearchTab.BOOKS) {
                            if (bookResults.isNotEmpty()) {
                                if (activeTab == SearchTab.ALL) {
                                    // 全部标签下显示分组标题
                                    item { SectionHeader("书籍", bookResults.size) }
                                }
                                items(bookResults) { book -> BookResultCard(book, onBookClick) }
                            }
                        }

                        // 帖子结果
                        if (activeTab == SearchTab.ALL || activeTab == SearchTab.POSTS) {
                            if (postResults.isNotEmpty()) {
                                if (activeTab == SearchTab.ALL) {
                                    item { SectionHeader("帖子", postResults.size) }
                                }
                                items(postResults) { post -> PostResultCard(post, onPostClick) }
                            }
                        }

                        // 用户结果
                        if (activeTab == SearchTab.ALL || activeTab == SearchTab.USERS) {
                            if (userResults.isNotEmpty()) {
                                if (activeTab == SearchTab.ALL) {
                                    item { SectionHeader("用户", userResults.size) }
                                }
                                items(userResults) { user -> UserResultCard(user, onUserClick) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 分组标题组件
 *
 * 在"全部"标签页下用于区隔不同类型的结果。
 * 显示类型名称和结果数量。
 *
 * @param title 类型名称（如"书籍"、"帖子"、"用户"）
 * @param count 该类型结果数量
 */
@Composable
private fun SectionHeader(title: String, count: Int) {
    Text(
        "$title · $count 条结果",
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
    )
}

/**
 * 书籍搜索结果卡片
 *
 * 展示单本书籍的搜索结果，包含封面缩略图、书名、作者和评分信息。
 * 采用横向布局（左封面 + 右信息）。
 *
 * @param book    搜索结果中的书籍数据
 * @param onClick 点击该卡片时的回调
 */
@Composable
private fun BookResultCard(book: BookDto, onClick: (BookDto) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick(book) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // 封面缩略图
            AsyncImage(
                model = book.coverUrl,
                contentDescription = null,
                modifier = Modifier.width(60.dp).height(90.dp).clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(book.title, fontFamily = FontFamily.Default, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(book.author, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("评分 ${book.rating}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${book.readerCount} 读者", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

/**
 * 帖子搜索结果卡片
 *
 * 展示单条帖子的搜索结果，包含作者、内容和互动数据。
 * 内容最多截取 120 个字符。
 *
 * @param post    搜索结果中的帖子数据
 * @param onClick 点击该卡片时的回调
 */
@Composable
private fun PostResultCard(post: PostDto, onClick: (PostDto) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick(post) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 作者 + 时间
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Outlined.Article, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text(post.authorName ?: "用户", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Text(post.createdAt.take(10), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }
            // 内容摘要（最多 120 字符）
            Text(
                post.content.take(120),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp
            )
            // 互动数据（点赞数 + 评论数）
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.FavoriteBorder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${post.likes}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${post.comments}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

/**
 * 用户搜索结果卡片
 *
 * 展示单个用户的搜索结果，包含头像、用户名、ID 和简介。
 * 右侧有箭头图标表示可点击进入用户主页。
 *
 * @param user    搜索结果中的用户数据
 * @param onClick 点击该卡片时的回调
 */
@Composable
private fun UserResultCard(user: UserDto, onClick: (UserDto) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick(user) },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 头像：有图片用 AsyncImage，无图片用默认图标
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (user.avatarUrl != null) {
                    AsyncImage(
                        model = user.avatarUrl,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(Icons.Outlined.Person, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user.username, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "ID: ${user.id}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                }
                if (!user.bio.isNullOrBlank()) {
                    Text(user.bio, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
        }
    }
}
