package com.bookmate.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.BookshelfItemDto
import com.bookmate.app.ui.components.PullToRefreshWrapper
import com.bookmate.app.ui.components.SkeletonShelfGrid

@Composable
internal fun ShelfScreenContent(
    shelf: List<BookshelfItemDto>,
    listMode: Boolean,
    onToggleMode: () -> Unit,
    onStartReader: (BookshelfItemDto?) -> Unit,
    onBookClick: (BookshelfItemDto) -> Unit,
    onRemoveBook: (Long) -> Unit,
    onAddBook: () -> Unit = {},
    loading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var removingBookId by remember { mutableStateOf<Long?>(null) }
    var selectedCategory by remember { mutableStateOf("全部") }
    var sortMode by remember { mutableStateOf("默认") }

    val categories = listOf("全部", "阅读中", "已读完", "未开始")
    val sortOptions = listOf("默认", "书名 A-Z", "进度")

    val filteredShelf = remember(shelf, selectedCategory, sortMode) {
        val filtered = when (selectedCategory) {
            "全部" -> shelf
            "阅读中" -> shelf.filter { it.progress in 1..99 }
            "已读完" -> shelf.filter { it.progress >= 100 || it.status == "completed" }
            "未开始" -> shelf.filter { it.progress == 0 }
            else -> shelf
        }
        when (sortMode) {
            "书名 A-Z" -> filtered.sortedBy { it.title }
            "进度" -> filtered.sortedByDescending { it.progress }
            else -> filtered
        }
    }

    if (loading && shelf.isEmpty() && !isRefreshing) {
        SkeletonShelfGrid(modifier = modifier)
        return
    }

    PullToRefreshWrapper(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Text("Bookmate", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("我的书架", style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (!listMode) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .padding(6.dp)
                ) {
                    Icon(Icons.Outlined.GridView, null, tint = if (!listMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.clickable { onToggleMode() })
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (listMode) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .padding(6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, null, tint = if (listMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.clickable { onToggleMode() })
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                val count = when (category) {
                    "全部" -> shelf.size
                    "阅读中" -> shelf.count { it.progress in 1..99 }
                    "已读完" -> shelf.count { it.progress >= 100 || it.status == "completed" }
                    "未开始" -> shelf.count { it.progress == 0 }
                    else -> 0
                }
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategory = category },
                    label = { Text("$category ($count)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = null
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            sortOptions.forEach { option ->
                FilterChip(
                    selected = sortMode == option,
                    onClick = { sortMode = option },
                    label = { Text(option, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    border = null
                )
            }
        }

        if (!listMode) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (filteredShelf.isEmpty()) {
                    Card(
                        Modifier
                            .width(164.dp)
                            .height(270.dp)
                            .clickable { onAddBook() },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "添加书籍",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "开始你的阅读之旅",
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    filteredShelf.forEach { item ->
                        Card(
                            modifier = Modifier.width(164.dp)
                                .shadow(6.dp, RoundedCornerShape(12.dp), clip = false),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Box {
                                Column {
                                    AsyncImage(
                                        item.coverUrl,
                                        null,
                                        Modifier
                                            .fillMaxWidth()
                                            .height(228.dp)
                                    )
                                    Column(Modifier.padding(12.dp)) {
                                        TextButton(onClick = { onBookClick(item) }, contentPadding = PaddingValues(0.dp)) {
                                            Text(item.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth((item.progress / 100f).coerceIn(0f, 1f))
                                                    .height(6.dp)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text("${item.progress}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        removingBookId = item.bookId
                                    },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
                                ) {
                                    Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filteredShelf.isEmpty()) {
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onAddBook() },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.Add,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    "添加书籍",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "开始你的阅读之旅",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                } else {
                    filteredShelf.forEach { item ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    item.coverUrl,
                                    null,
                                    Modifier
                                        .width(62.dp)
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onBookClick(item) }, contentPadding = PaddingValues(0.dp)) {
                                        Text(item.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Box(
                                            Modifier
                                                .fillMaxWidth((item.progress / 100f).coerceIn(0f, 1f))
                                                .height(6.dp)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    Text("第 ${item.currentPage} 页 · ${item.progress}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    IconButton(
                                        onClick = { removingBookId = item.bookId },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                    }
                                    FilledTonalButton(
                                        onClick = { onStartReader(item) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), contentColor = MaterialTheme.colorScheme.primary)
                                    ) {
                                        Text("继续阅读", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onStartReader(null) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("继续阅读", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
        }

        val lastRead = shelf.firstOrNull { it.progress > 0 && it.progress < 100 }
        if (lastRead != null) {
            Card(
                modifier = Modifier.shadow(6.dp, RoundedCornerShape(16.dp), clip = false),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(lastRead.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("第 ${lastRead.currentPage} 页", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    Text(
                        "阅读进度 ${lastRead.progress}%",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { (lastRead.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }

    if (removingBookId != null) {
        AlertDialog(
            onDismissRequest = { removingBookId = null },
            title = { Text("确认移除") },
            text = { Text("确定要从书架中移除这本书吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        removingBookId?.let { onRemoveBook(it) }
                        removingBookId = null
                    }
                ) {
                    Text("确认移除")
                }
            },
            dismissButton = {
                TextButton(onClick = { removingBookId = null }) {
                    Text("取消")
                }
            }
        )
    }
    }
}
