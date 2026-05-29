package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.BookDetailUi
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.components.CardElevation
import com.bookmate.app.ui.theme.AppGradients
import com.bookmate.app.ui.theme.CategoryThemed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    detail: BookDetailUi,
    onBack: () -> Unit,
    onStartReader: () -> Unit,
    onAddToShelf: () -> Unit,
    onOpenAi: () -> Unit,
    onShare: () -> Unit,
    onDownload: () -> Unit = {},
    isDownloaded: Boolean = false,
    isInShelf: Boolean = false,
    addShelfLoading: Boolean,
    onWriteReview: () -> Unit = {},
    onBuddyRead: () -> Unit = {},
    reviews: List<com.bookmate.app.data.remote.ReviewDto> = emptyList(),
    reviewStats: com.bookmate.app.data.remote.ReviewStats? = null,
    onRegenerateSummary: () -> Unit = {},
    aiSummaryLoading: Boolean = false,
    onGenerateReview: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var aiSummaryExpanded by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showReviewExpanded by remember { mutableStateOf(false) }

    CategoryThemed(category = detail.category) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        TopAppBar(
            title = { Text("书友", style = MaterialTheme.typography.headlineLarge) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) } },
            actions = {
                IconButton(onClick = onOpenAi) { Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
                IconButton(onClick = { showMoreMenu = true }) { Icon(Icons.Outlined.MoreVert, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        Box(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BookCover3D(
                    imageUrl = detail.coverUrl,
                    modifier = Modifier
                        .width(170.dp)
                        .height(255.dp),
                    title = detail.title,
                    showTitle = false
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    GradientText(
                        text = detail.title,
                        fontSize = 32.sp,
                        gradientColors = AppGradients.Primary,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 38.sp
                    )
                    Text("作者：${detail.author}", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, fontFamily = FontFamily.Default, fontStyle = FontStyle.Italic)

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (detail.category.isNotBlank()) {
                            AssistChip(onClick = onOpenAi, label = { Text(detail.category) })
                        } else {
                            AssistChip(onClick = onOpenAi, label = { Text("文学") })
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetaItem(detail.ratingLabel, "评分")
                        MetaItem(detail.readerLabel, "读者")
                        MetaItem(detail.pageLabel, "页数")
                    }
                }
            }
        }

        ModernCard(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .offset(y = (-8).dp),
            elevation = CardElevation.Large
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GradientButton(
                        onClick = onStartReader,
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AutoStories, null, tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("开始阅读", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                    OutlinedButton(
                        onClick = onAddToShelf,
                        modifier = Modifier.weight(1f).height(52.dp),
                        enabled = !addShelfLoading && !isInShelf,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            if (isInShelf) Icons.Outlined.Check else Icons.Outlined.BookmarkAdd,
                            null
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isInShelf -> "已在书架"
                                addShelfLoading -> "添加中..."
                                else -> "加入书架"
                            }
                        )
                    }
                }

                // 共读伙伴 - 更显眼的邀请入口
                Card(
                    onClick = onBuddyRead,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFF8E1)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "寻找共读伙伴",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "与书友一起阅读，让阅读更有趣",
                                fontSize = 13.sp,
                                color = Color(0xFFBF360C).copy(alpha = 0.7f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFB74D),
                            modifier = Modifier
                        ) {
                            Row(
                                Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.People,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "邀请好友",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                // 次要操作：分享 + 下载
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onShare,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp)
                    ) {
                        Text("分享", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                    }

                    OutlinedButton(
                        onClick = onDownload,
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = ButtonDefaults.outlinedButtonBorder.copy(width = 1.dp),
                        enabled = !isDownloaded
                    ) {
                        Icon(
                            if (isDownloaded) Icons.Outlined.Check else Icons.Outlined.Download,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (isDownloaded) "已下载" else "下载", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                    }
                }
            }
        }

        ModernCard(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            elevation = CardElevation.Medium
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        GradientText(
                            text = "AI 书评摘要",
                            fontSize = 22.sp,
                            gradientColors = AppGradients.Primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = { aiSummaryExpanded = !aiSummaryExpanded }) {
                        Icon(
                            if (aiSummaryExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onRegenerateSummary, enabled = !aiSummaryLoading) {
                        if (aiSummaryLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(Icons.Outlined.Refresh, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Text(
                    detail.aiSummary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 26.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = if (aiSummaryExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
                GradientButton(
                    onClick = onOpenAi,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ) {
                    Text("向 AI 咨询这本书...", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Reviews Section
        if (reviewStats != null && reviewStats.count > 0) {
            ModernCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                elevation = CardElevation.Medium
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Star, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            GradientText("读者评价", fontSize = 22.sp, gradientColors = AppGradients.Primary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onWriteReview) { Text("写评价") }
                    }

                    // Rating summary
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(String.format("%.1f", reviewStats.avgRating), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Column {
                            Row { repeat(5) { i ->
                                Icon(
                                    if (i < reviewStats.avgRating.toInt()) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                    null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)
                                )
                            }}
                            Text("${reviewStats.count} 条评价", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Review list
                    reviews.take(if (showReviewExpanded) reviews.size else 2).forEach { review ->
                        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(review.username, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                repeat(5) { i ->
                                    Icon(if (i < review.rating) Icons.Outlined.Star else Icons.Outlined.StarOutline, null,
                                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                Text(review.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!review.content.isNullOrBlank()) {
                                Text(review.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
                            }
                            if (!review.pros.isNullOrBlank()) {
                                Text("优点：${review.pros}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            if (!review.cons.isNullOrBlank()) {
                                Text("不足：${review.cons}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }

                    if (reviews.size > 2) {
                        TextButton(onClick = { showReviewExpanded = !showReviewExpanded }) {
                            Text(if (showReviewExpanded) "收起" else "查看全部 ${reviews.size} 条评价")
                        }
                    }
                }
            }
        } else {
            ModernCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                elevation = CardElevation.Small
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Star, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                        Spacer(Modifier.width(8.dp))
                        Text("暂无评价", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                    }
                    TextButton(onClick = onWriteReview) { Text("首条评价") }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
    } // CategoryThemed

    if (showMoreMenu) {
        AlertDialog(
            onDismissRequest = { showMoreMenu = false },
            title = { Text("更多操作") },
            text = {
                Column {
                    TextButton(
                        onClick = { showMoreMenu = false; onShare() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Icon(Icons.Outlined.IosShare, null)
                            Spacer(Modifier.width(8.dp))
                            Text("分享")
                        }
                    }
                    TextButton(
                        onClick = { showMoreMenu = false; onAddToShelf() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                            Icon(Icons.Outlined.BookmarkAdd, null)
                            Spacer(Modifier.width(8.dp))
                            Text("收藏")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoreMenu = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun MetaItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = FontFamily.Default, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}
