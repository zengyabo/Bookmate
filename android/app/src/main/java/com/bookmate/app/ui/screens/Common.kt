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
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.headlineLarge)
            }
        },
        actions = {
            if (showSearch) {
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                }
            }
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
 * Renders post content with support for markdown image syntax ![alt](url).
 * Images are displayed inline, and the markdown syntax is stripped from the text.
 */
@Composable
internal fun PostContent(
    content: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    lineHeight: androidx.compose.ui.unit.TextUnit = 24.sp,
    fontSize: androidx.compose.ui.unit.TextUnit = 14.sp
) {
    val imageRegex = Regex("""!\[.*?\]\((https?://[^\s)]+)\)""")
    val images = imageRegex.findAll(content).map { it.groupValues[1] }.toList()
    val cleanText = imageRegex.replace(content, "").trim()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
