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
    var selectedTab by remember { mutableStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    val dataState = produceState(initialValue = emptyList<com.bookmate.app.data.model.BookmarkNoteDto>()) {
        value = loadBookmarksNotes()
    }
    val allData = remember(dataState.value) { dataState.value }
    val filtered = remember(allData, searchQuery) {
        if (searchQuery.isBlank()) allData
        else allData.filter {
            it.content.contains(searchQuery, ignoreCase = true) ||
            it.note?.contains(searchQuery, ignoreCase = true) == true ||
            it.bookTitle?.contains(searchQuery, ignoreCase = true) == true
        }
    }
    val availableBooks = remember(allData) {
        allData.mapNotNull { it.bookTitle }.distinct().sorted()
    }
    var selectedBook by remember { mutableStateOf<String?>(null) }
    val displayData = remember(filtered, selectedBook) {
        if (selectedBook == null) filtered
        else filtered.filter { it.bookTitle == selectedBook }
    }
    val displayBookmarks = remember(displayData) { displayData.filter { it.type == "bookmark" } }
    val displayNotes = remember(displayData) { displayData.filter { it.type == "note" } }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("书签与笔记", fontWeight = FontWeight.Bold, fontFamily = FontFamily.Default) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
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

        if (availableBooks.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedBook == null,
                    onClick = { selectedBook = null },
                    label = { Text("全部", fontSize = 12.sp) }
                )
                availableBooks.take(8).forEach { book ->
                    FilterChip(
                        selected = selectedBook == book,
                        onClick = { selectedBook = if (selectedBook == book) null else book },
                        label = { Text(book.take(10), fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }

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
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(displayBookmarks, key = { it.id }) { bookmark ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { bookmark.page?.let { onJumpToPage(it) } },
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(Modifier.padding(16.dp)) {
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
                                                Text(
                                                    "第 ${bookmark.page} 页",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                        Text(
                                            bookmark.createdAt.take(10),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                            fontFamily = FontFamily.Default
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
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
                                    // Quote block for selected text
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f))
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            buildAnnotatedString {
                                                withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)) {
                                                    append("“${note.content}”")
                                                }
                                            },
                                            lineHeight = 22.sp
                                        )
                                    }
                                    // Note content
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

private fun buildExportMarkdown(data: List<com.bookmate.app.data.model.BookmarkNoteDto>): String {
    val bookmarks = data.filter { it.type == "bookmark" }
    val notes = data.filter { it.type == "note" }
    val sb = StringBuilder()
    sb.appendLine("# 我的阅读笔记")
    sb.appendLine()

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
