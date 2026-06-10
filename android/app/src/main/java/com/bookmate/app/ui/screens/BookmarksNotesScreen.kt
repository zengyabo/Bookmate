/**
 * 书签与笔记屏幕
 *
 * 该文件定义了 BookMate 应用中"书签与笔记"功能的所有 UI 组件。
 * 用户可以查看、搜索和筛选阅读时创建的书签和笔记，
 * 支持按书籍筛选、Tab 切换书签/笔记视图，以及导出为 Markdown 格式。
 * 主要组件包括：
 * - BookmarksNotesScreen: 书签与笔记主屏幕
 * - buildExportMarkdown: 构建 Markdown 导出文本的工具函数
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.ui.components.EmptyBookmarks
import com.bookmate.app.ui.components.EmptySearch
import com.bookmate.app.ui.components.EmptyStateBase

/**
 * 书签与笔记主屏幕
 *
 * 展示用户所有书签和笔记的列表，支持搜索、按书籍筛选和 Tab 切换。
 * 点击书签或笔记卡片可跳转到对应页面。右上角提供导出按钮，
 * 可将所有数据导出为 Markdown 格式文本。
 *
 * @param onBack 返回上一页的回调
 * @param onJumpToPage 跳转到指定页码的回调，参数为页码
 * @param loadBookmarksNotes 异步加载所有书签和笔记数据的挂起函数
 * @param onDelete 删除指定书签/笔记的挂起函数，参数为 ID，返回是否成功
 * @param onExport 导出数据的回调，参数为 Markdown 格式的字符串
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksNotesScreen(
    onBack: () -> Unit,
    onJumpToPage: (Int) -> Unit,
    loadBookmarksNotes: suspend () -> List<com.bookmate.app.data.model.BookmarkNoteDto>,
    onDelete: suspend (Long) -> Boolean = { false },
    onExport: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 当前选中的 Tab：0=书签，1=笔记
    var selectedTab by remember { mutableStateOf(0) }
    // 搜索关键词
    var searchQuery by remember { mutableStateOf("") }
    // 使用 produceState 异步加载数据
    val dataState = produceState(initialValue = emptyList<com.bookmate.app.data.model.BookmarkNoteDto>()) {
        value = loadBookmarksNotes()
    }
    val allData = remember(dataState.value) { dataState.value }
    // 根据搜索关键词过滤数据：匹配内容、笔记或书名
    val filtered = remember(allData, searchQuery) {
        if (searchQuery.isBlank()) allData
        else allData.filter {
            it.content.contains(searchQuery, ignoreCase = true) ||
            it.note?.contains(searchQuery, ignoreCase = true) == true ||
            it.bookTitle?.contains(searchQuery, ignoreCase = true) == true
        }
    }
    // 可用的书籍列表（用于筛选芯片），去重排序
    val availableBooks = remember(allData) {
        allData.mapNotNull { it.bookTitle }.distinct().sorted()
    }
    // 当前选中的书籍筛选（null 表示显示全部）
    var selectedBook by remember { mutableStateOf<String?>(null) }
    // 最终展示的数据：先按搜索过滤，再按书籍筛选
    val displayData = remember(filtered, selectedBook) {
        if (selectedBook == null) filtered
        else filtered.filter { it.bookTitle == selectedBook }
    }
    // 从展示数据中分离书签和笔记
    val displayBookmarks = remember(displayData) { displayData.filter { it.type == "bookmark" } }
    val displayNotes = remember(displayData) { displayData.filter { it.type == "note" } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏：标题 + 返回 + 导出按钮
        TopAppBar(
            title = { Text("书签与笔记", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
                // 仅在有数据时显示导出按钮
                if (allData.isNotEmpty()) {
                    IconButton(onClick = {
                        val md = buildExportMarkdown(allData)
                        onExport(md)
                    }) {
                        Icon(Icons.Outlined.IosShare, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 搜索输入框
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("搜索书签或笔记...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(20.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Outlined.Close, null, modifier = Modifier.size(18.dp))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        // 书籍筛选芯片行：仅在有 2 本以上书时显示，可水平滚动
        if (availableBooks.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // "全部" 筛选芯片
                FilterChip(
                    selected = selectedBook == null,
                    onClick = { selectedBook = null },
                    label = { Text("全部", fontSize = 12.sp) }
                )
                // 每本书一个筛选芯片，最多显示 8 本
                availableBooks.take(8).forEach { book ->
                    FilterChip(
                        selected = selectedBook == book,
                        onClick = { selectedBook = if (selectedBook == book) null else book }, // 再次点击取消选中
                        label = { Text(book.take(10), fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        // Tab 行：书签 / 笔记，显示各自数量
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Bookmark, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("书签 (${displayBookmarks.size})")
                    }
                }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("笔记 (${displayNotes.size})")
                    }
                }
            )
        }

        if (displayData.isEmpty()) {
            // 空状态：区分搜索无结果、无书签、无笔记三种情况
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (searchQuery.isNotBlank()) {
                    EmptySearch(title = "没有找到匹配的内容", subtitle = "试试调整搜索关键词")
                } else if (selectedTab == 0) {
                    EmptyBookmarks()
                } else {
                    EmptyStateBase(
                        icon = Icons.Outlined.EditNote,
                        title = "还没有笔记",
                        subtitle = "阅读时选中文字即可添加笔记",
                        accentColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else {
            when (selectedTab) {
                0 -> {
                    // 书签列表
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayBookmarks, key = { it.id }) { bookmark ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { bookmark.page?.let { onJumpToPage(it) } }, // 点击跳转到对应页码
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    // 头部：图标 + 书名/页码 + 创建时间
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Bookmark,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                // 书名（主色调）
                                                if (!bookmark.bookTitle.isNullOrBlank()) {
                                                    Text(
                                                        "《${bookmark.bookTitle}》",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                // 页码
                                                Text(
                                                    "第 ${bookmark.page} 页",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        // 创建时间（取前10字符，即日期部分）
                                        Text(
                                            bookmark.createdAt.take(10),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    // 书签内容：浅色背景框
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            bookmark.content,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            lineHeight = 22.sp,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // 笔记列表
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayNotes, key = { it.id }) { note ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { note.page?.let { onJumpToPage(it) } },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    // 头部：图标 + 书名/页码 + 创建时间
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Outlined.EditNote,
                                                    null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column {
                                                // 书名（次要色）
                                                if (!note.bookTitle.isNullOrBlank()) {
                                                    Text(
                                                        "《${note.bookTitle}》",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.secondary,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    "第 ${note.page} 页",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Text(
                                            note.createdAt.take(10),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    // 原文引用块：斜体样式，次要容器色背景
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            buildAnnotatedString {
                                                // 使用 AnnotatedString 实现斜体引文效果
                                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)) {
                                                    append("\"${note.content}\"")
                                                }
                                            },
                                            lineHeight = 22.sp
                                        )
                                    }
                                    // 用户笔记内容：左侧竖线装饰
                                    if (!note.note.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Row {
                                            Box(
                                                Modifier
                                                    .width(3.dp)
                                                    .height(40.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f))
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                note.note,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                lineHeight = 22.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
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
 * 构建 Markdown 格式的导出文本
 *
 * 将书签和笔记数据格式化为 Markdown，分为"书签"和"笔记"两个章节，
 * 末尾附加 BookMate 品牌标识。
 *
 * @param data 待导出的书签和笔记数据列表
 * @return Markdown 格式的字符串，可直接分享或保存
 */
private fun buildExportMarkdown(data: List<com.bookmate.app.data.model.BookmarkNoteDto>): String {
    val bookmarks = data.filter { it.type == "bookmark" }
    val notes = data.filter { it.type == "note" }
    val sb = StringBuilder()
    sb.appendLine("# 我的阅读笔记")
    sb.appendLine()

    // 书签章节
    if (bookmarks.isNotEmpty()) {
        sb.appendLine("## 书签")
        sb.appendLine()
        bookmarks.forEach { b ->
            val bookInfo = if (!b.bookTitle.isNullOrBlank()) "《${b.bookTitle}》" else ""
            sb.appendLine("- **${bookInfo}第${b.page}页** — ${b.content}")
            sb.appendLine("  _${b.createdAt}_")
            sb.appendLine()
        }
    }

    // 笔记章节
    if (notes.isNotEmpty()) {
        sb.appendLine("## 笔记")
        sb.appendLine()
        notes.forEach { n ->
            val bookInfo = if (!n.bookTitle.isNullOrBlank()) "《${n.bookTitle}》" else ""
            sb.appendLine("- **${bookInfo}第${n.page}页**")
            sb.appendLine("  > ${n.content}")
            if (!n.note.isNullOrBlank()) {
                sb.appendLine("  ${n.note}")
            }
            sb.appendLine("  _${n.createdAt}_")
            sb.appendLine()
        }
    }

    sb.appendLine("---")
    sb.appendLine("由 BookMate 读书笔记导出")
    return sb.toString()
}
