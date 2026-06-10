/**
 * 书友共读榜（全部）屏幕
 *
 * 该文件定义了 BookMate 应用中"书友共读榜"完整列表的 UI 组件。
 * 以垂直滚动列表形式展示所有书籍，每本书显示封面、书名、作者、
 * 评分和阅读人数，并提供查看详情按钮。
 * 空状态下显示 4 个骨架占位卡。
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.BookDto

/**
 * 书友共读榜全部书籍列表屏幕
 *
 * 展示完整的书籍列表，每本书显示封面缩略图、书名、作者、评分和阅读人数。
 * 点击书名或"查看"按钮可跳转到书籍详情。
 *
 * @param books 书籍数据列表
 * @param onBack 返回回调
 * @param onBookClick 点击书籍的回调（传入完整 BookDto）
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookListScreen(
    books: List<BookDto>,
    onBack: () -> Unit,
    onBookClick: (BookDto) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部导航栏：透明背景
        TopAppBar(
            title = {
                Text(
                    "书友共读榜（全部）",
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 22.sp
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        if (books.isEmpty()) {
            // 空状态：显示 4 个骨架占位卡片（灰色矩形）
            repeat(4) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(96.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        } else {
            // 书籍列表
            books.forEach { book ->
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
                        // 书籍封面缩略图
                        AsyncImage(
                            model = book.coverUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .width(62.dp)
                                .height(88.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        // 书籍信息：书名（可点击）、作者、评分和阅读人数
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { onBookClick(book) }, contentPadding = PaddingValues(0.dp)) {
                                Text(book.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Text(book.author, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            Text("评分 ${book.rating} · 读?${book.readerCount}", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                        }
                        // "查看"按钮：全圆角药丸形
                        OutlinedButton(
                            onClick = { onBookClick(book) },
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text("查看", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}
