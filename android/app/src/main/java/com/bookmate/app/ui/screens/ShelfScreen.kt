/**
 * ShelfScreen.kt — BookMate 书架页面
 *
 * 本文件实现了用户个人书架的全部 UI 逻辑。
 * 书架是用户管理阅读进度和书籍收藏的核心界面。
 *
 * 页面结构（从上到下）：
 * 1. 品牌标识 + 页面标题"我的书架"
 * 2. 视图模式切换按钮（网格 / 列表）
 * 3. 分类筛选标签（全部 / 阅读中 / 已读完 / 未开始）
 * 4. 排序选项（默认 / 书名 A-Z / 进度）
 * 5. 书籍展示区（网格或列表模式，支持过滤和排序后的结果）
 * 6. 底部"继续阅读"按钮
 * 7. 最近阅读的书籍进度卡片
 * 8. 书架移除确认对话框
 *
 * 设计理念：
 * - 提供网格和列表两种视图模式，适应不同用户偏好
 * - 支持按阅读状态筛选和多种排序方式
 * - 每本书展示封面、书名、阅读进度条
 * - 空书架时显示"添加书籍"引导卡片
 * - 使用 AlertDialog 确认移除操作，防止误删
 */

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

/**
 * 书架页面主内容组件
 *
 * 渲染用户书架的全部内容，支持分类筛选、排序和两种视图模式。
 * 包含添加书籍引导、阅读进度展示和书籍移除确认等功能。
 *
 * @param shelf          书架中的书籍列表（每个 item 包含书名、封面、进度等信息）
 * @param listMode       当前视图模式：true 为列表模式，false 为网格模式
 * @param onToggleMode   切换视图模式（网格/列表）的回调
 * @param onStartReader  开始阅读某本书的回调，传入 null 表示使用默认或上次阅读的书籍
 * @param onBookClick    用户点击某本书时的回调
 * @param onRemoveBook   用户确认移除某本书时的回调，传入要移除的书籍 ID
 * @param onAddBook      用户点击"添加书籍"引导卡片时的回调
 * @param loading        是否正在加载中（true 时显示骨架屏）
 * @param isRefreshing   是否正在下拉刷新中
 * @param onRefresh      触发下拉刷新的回调
 * @param modifier       可选的 Modifier
 */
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
    // 当前待移除的书籍 ID（非 null 时弹出确认对话框）
    var removingBookId by remember { mutableStateOf<Long?>(null) }
    // 当前选中的分类筛选标签
    var selectedCategory by remember { mutableStateOf("全部") }
    // 当前选中的排序方式
    var sortMode by remember { mutableStateOf("默认") }

    val categories = listOf("全部", "阅读中", "已读完", "未开始")
    val sortOptions = listOf("默认", "书名 A-Z", "进度")

    // ── 根据分类和排序条件过滤书籍列表 ──
    // 使用 remember 缓存过滤结果，仅在 shelf / selectedCategory / sortMode 变化时重新计算
    val filteredShelf = remember(shelf, selectedCategory, sortMode) {
        // 第一步：按阅读状态分类筛选
        val filtered = when (selectedCategory) {
            "全部" -> shelf
            "阅读中" -> shelf.filter { it.progress in 1..99 }      // 进度 1%～99% 表示正在阅读
            "已读完" -> shelf.filter { it.progress >= 100 || it.status == "completed" }  // 进度 100% 或状态标记为已完成
            "未开始" -> shelf.filter { it.progress == 0 }          // 进度为 0 表示尚未开始
            else -> shelf
        }
        // 第二步：按排序方式排列
        when (sortMode) {
            "书名 A-Z" -> filtered.sortedBy { it.title }
            "进度" -> filtered.sortedByDescending { it.progress }
            else -> filtered
        }
    }

    // 首次加载且无数据时显示骨架屏，避免空白闪烁
    if (loading && shelf.isEmpty() && !isRefreshing) {
        SkeletonShelfGrid(modifier = modifier)
        return
    }

    // ── 下拉刷新包装器 ──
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
        // ── 品牌名称 ──
        Text("Bookmate", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurface)

        // ── 标题行 + 视图模式切换 ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("我的书架", style = MaterialTheme.typography.headlineMedium)
            // 视图模式切换按钮组：表面变体背景 + 圆角轮廓
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                // 网格模式按钮：选中时白色背景高亮
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (!listMode) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .padding(6.dp)
                ) {
                    Icon(Icons.Outlined.GridView, null, tint = if (!listMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.clickable { onToggleMode() })
                }
                Spacer(Modifier.width(6.dp))
                // 列表模式按钮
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

        // ── 分类筛选标签行（横向滚动） ──
        // 每个标签显示该分类下的书籍数量，方便用户了解分布
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { category ->
                val isSelected = selectedCategory == category
                // 计算各分类下的书籍数量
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
                    border = null  // 不显示边框，与标签整体风格一致
                )
            }
        }

        // ── 排序选项行（横向滚动） ──
        // 使用较小字号的 FilterChip 与分类标签形成层次区分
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

        // ── 书籍展示区（网格模式） ──
        if (!listMode) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (filteredShelf.isEmpty()) {
                    // 空书架时显示"添加书籍"引导卡片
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
                    // 正常展示书籍卡片（网格模式）
                    filteredShelf.forEach { item ->
                        Card(
                            modifier = Modifier.width(164.dp)
                                .shadow(6.dp, RoundedCornerShape(12.dp), clip = false),  // 卡片阴影增加层次感
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Box {
                                Column {
                                    // 书籍封面图片（使用 Coil 异步加载）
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
                                        // 阅读进度条：轨道 + 填充条
                                        Box(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        ) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth((item.progress / 100f).coerceIn(0f, 1f))  // 按百分比填充
                                                    .height(6.dp)
                                                    .background(MaterialTheme.colorScheme.primary)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text("${item.progress}%", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                    }
                                }
                                // 右上角删除按钮：半透明圆形背景 + 删除图标
                                IconButton(
                                    onClick = {
                                        removingBookId = item.bookId  // 触发确认对话框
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
            // ── 书籍展示区（列表模式） ──
            // 列表模式以更紧凑的横向布局展示，适合快速浏览
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (filteredShelf.isEmpty()) {
                    // 空书架引导（列表版）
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
                    // 列表模式下每本书的展示：左侧封面 + 右侧信息 + 操作按钮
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
                                // 左侧：书籍封面缩略图
                                AsyncImage(
                                    item.coverUrl,
                                    null,
                                    Modifier
                                        .width(62.dp)
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                // 中间：书名 + 阅读进度条 + 页码信息
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onBookClick(item) }, contentPadding = PaddingValues(0.dp)) {
                                        Text(item.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    // 进度条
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
                                // 右侧：删除和继续阅读按钮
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

        // ── 底部"继续阅读"大按钮 ──
        // 传入 null 时表示使用系统记录的当前阅读书籍或最近阅读的书籍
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

        // ── 最近阅读进度卡片 ──
        // 仅在有正在阅读的书籍时显示，展示当前进度信息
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
                    // 线性进度条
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

    // ── 书架移除确认对话框 ──
    // 用户点击删除按钮后弹出，防止误操作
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
