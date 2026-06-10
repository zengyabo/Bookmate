/**
 * 公共 UI 组件
 *
 * 该文件定义了 BookMate 应用中多个屏幕共用的 Composable 组件。
 * 包括带有品牌标识和通知徽章的顶栏（TopBrand），以及支持
 * 内联图片渲染和 Markdown 图片语法过滤的帖子内容组件（PostContent）。
 *
 * 主要组件包括：
 * - TopBrand: 品牌顶栏，包含搜索和通知图标
 * - PostContent: 帖子内容渲染组件，支持内联图片
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search

import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * 品牌顶栏组件
 *
 * 应用内多个主屏幕共用的顶部导航栏，包含：
 * - 左侧：品牌图标（书本图标） + 标题文字
 * - 右侧：可选的搜索按钮、可配置的通知按钮（带未读数字徽章）
 *
 * @param title 标题文字，默认为 "Bookmate"
 * @param showSearch 是否显示搜索按钮
 * @param onSearchClick 点击搜索按钮的回调
 * @param notificationCount 未读通知数量，显示在通知图标右上角的徽章中
 * @param onNotifications 点击通知按钮的回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TopBrand(
    title: String = "Bookmate",
    showSearch: Boolean = false,
    onSearchClick: () -> Unit = {},
    notificationCount: Long = 0,
    onNotifications: () -> Unit = {}
) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 品牌图标：书本（主色）
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge)
            }
        },
        actions = {
            // 搜索按钮（可选显示）
            if (showSearch) {
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
            // 通知按钮：当 notificationCount >= 0 时显示
            // 大于 0 时会在图标右上角添加一个带数字的 Badge
            if (notificationCount >= 0) {
                IconButton(onClick = onNotifications) {
                    Icon(Icons.Outlined.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    if (notificationCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(notificationCount.toString(), fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    )
}

/**
 * 帖子内容渲染组件
 *
 * 解析并渲染帖子文本内容，支持 Markdown 图片语法（![alt](url)）。
 * 图片使用 AsyncImage 内联显示，Markdown 语法部分从显示文本中移除。
 * 图片和文本之间垂直排列，图片在上文本在下。
 *
 * @param content 原始帖子内容文本，可能包含 Markdown 图片语法
 * @param modifier 应用于根布局的 Modifier
 * @param maxLines 文本最大行数，超出后省略号截断，默认无限制
 * @param lineHeight 文本行高，默认 24sp
 * @param fontSize 文本字号，默认 14sp
 */
@Composable
internal fun PostContent(
    content: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: androidx.compose.ui.unit.TextUnit = 24.sp,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp
) {
    // 正则提取 Markdown 图片语法 ![alt](url) 中的 URL
    val imageRegex = Regex("""!\[.*?\]\((https?://[^\s)]+)\)""")
    val images = imageRegex.findAll(content).map { it.groupValues[1] }.toList()
    // 移除图片 Markdown 语法，只保留纯文本
    val cleanText = imageRegex.replace(content, "").trim()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 内联图片渲染：每张图片独立显示，最大高度 320dp
        if (images.isNotEmpty()) {
            images.forEach { url ->
                AsyncImage(
                    model = url,
                    contentDescription = "帖子图片",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.FillWidth
                )
            }
        }
        // 纯文本渲染：仅当清理后有非空白内容时才显示
        if (cleanText.isNotBlank()) {
            Text(
                cleanText,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = lineHeight,
                fontSize = fontSize,
                maxLines = maxLines,
                overflow = if (maxLines < Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip
            )
        }
    }
}
