/**
 * DetailScreen.kt — BookMate 书籍详情页面
 *
 * 本文件实现了书籍详情页面的完整 UI，是用户了解书籍信息、
 * 查看 AI 摘要、阅读评价并决定是否开始阅读的核心界面。
 *
 * 页面结构（从上到下）：
 * 1. 顶部应用栏（返回按钮、AI 咨询按钮、更多操作菜单）
 * 2. 书籍信息区（3D 封面 + 书名/作者/分类/评分/读者/页数）
 * 3. 操作按钮卡（开始阅读、加入书架、共读伙伴邀请、分享、下载）
 * 4. AI 书评摘要卡（可展开/折叠 + 重新生成按钮）
 * 5. 读者评价区（评分概览 + 评价列表 + 写评价入口）
 * 6. 更多操作对话框（分享/收藏）
 *
 * 设计理念：
 * - 使用 CategoryThemed 包裹整体内容，根据书籍分类动态调整主题色
 * - 3D 封面组件 BookCover3D 营造真实的书籍视觉
 * - AI 摘要可展开/折叠，支持重新生成
 * - 评价区支持星级评分展示和分页查看
 * - 共读伙伴卡片使用暖色系（橙色），与常规操作区分
 * - 加入书架按钮在已加入/添加中等不同状态下显示不同文案
 */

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

/**
 * 书籍详情页面主组件
 *
 * 渲染单本书籍的完整详情信息，包括封面、元数据、AI 摘要、
 * 用户评价和操作按钮。是用户决定是否阅读的决策页面。
 *
 * @param detail             书籍详情数据（含封面、标题、作者、分类、AI 摘要等）
 * @param onBack             返回上一页的回调
 * @param onStartReader      开始阅读的回调（跳转到阅读器）
 * @param onAddToShelf       加入书架的回调
 * @param onOpenAi           打开 AI 咨询页（与 AI 讨论该书）的回调
 * @param onShare            分享书籍的回调
 * @param onDownload         下载书籍的回调
 * @param isDownloaded       书籍是否已下载
 * @param isInShelf          书籍是否已在书架中
 * @param addShelfLoading    加入书架操作是否正在处理中
 * @param onWriteReview      写评价的回调
 * @param onBuddyRead        寻找共读伙伴的回调
 * @param reviews            读者评价列表
 * @param reviewStats        评价统计信息（平均评分、评价数量）
 * @param onRegenerateSummary 重新生成 AI 摘要的回调
 * @param aiSummaryLoading    AI 摘要是否正在生成中
 * @param onGenerateReview    生成评价的回调
 * @param modifier           可选的 Modifier
 */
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
    // ── 本地状态 ──
    var aiSummaryExpanded by remember { mutableStateOf(false) }   // AI 摘要是否展开
    var showMoreMenu by remember { mutableStateOf(false) }        // 更多操作菜单是否显示
    var showReviewExpanded by remember { mutableStateOf(false) }  // 评价列表是否展开

    // ── 分类主题上下文 ──
    // CategoryThemed 根据书籍分类动态调整 Material3 颜色方案
    CategoryThemed(category = detail.category) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ── 顶部应用栏 ──
        TopAppBar(
            title = { Text("书友", style = MaterialTheme.typography.headlineLarge) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) } },
            actions = {
                // AI 咨询按钮
                IconButton(onClick = onOpenAi) { Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
                // 更多操作按钮
                IconButton(onClick = { showMoreMenu = true }) { Icon(Icons.Outlined.MoreVert, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
        )

        // ── 书籍信息区 ──
        // 表面变体背景 + 横向布局（左侧 3D 封面 + 右侧信息列）
        Box(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 20.dp, vertical = 24.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                // 左侧：3D 封面（170x255dp）
                BookCover3D(
                    imageUrl = detail.coverUrl,
                    modifier = Modifier
                        .width(170.dp)
                        .height(255.dp),
                    title = detail.title,
                    showTitle = false  // 3D 封面上不显示书名，右侧已有
                )
                // 右侧：书籍元信息
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    // 渐变色书名（大字号）
                    GradientText(
                        text = detail.title,
                        fontSize = 32.sp,
                        gradientColors = AppGradients.Primary,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 38.sp
                    )
                    Text("作者：${detail.author}", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, fontFamily = FontFamily.Default, fontStyle = FontStyle.Italic)

                    // 分类标签
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (detail.category.isNotBlank()) {
                            AssistChip(onClick = onOpenAi, label = { Text(detail.category) })
                        } else {
                            AssistChip(onClick = onOpenAi, label = { Text("文学") })  // 无分类时兜底显示"文学"
                        }
                    }

                    // 评分/读者/页数三列元数据
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetaItem(detail.ratingLabel, "评分")
                        MetaItem(detail.readerLabel, "读者")
                        MetaItem(detail.pageLabel, "页数")
                    }
                }
            }
        }

        // ── 操作按钮卡 ──
        // 使用负偏移（-8dp）使其上移，与信息区产生重叠过渡效果
        ModernCard(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .offset(y = (-8).dp),
            elevation = CardElevation.Large
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 第一行：开始阅读 + 加入书架（等宽按钮）
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 开始阅读按钮：渐变色主按钮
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
                    // 加入书架按钮：状态驱动，已加入/添加中/未加入三种显示
                    OutlinedButton(
                        onClick = onAddToShelf,
                        modifier = Modifier.weight(1f).height(52.dp),
                        enabled = !addShelfLoading && !isInShelf,  // 已在书架或正在添加时禁用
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
                                isInShelf -> "已在书架"       // 已添加状态
                                addShelfLoading -> "添加中..."  // 正在处理
                                else -> "加入书架"              // 默认状态
                            }
                        )
                    }
                }

                // ── 共读伙伴邀请卡片 ──
                // 暖色系（橙色），视觉上区别于常规功能
                Card(
                    onClick = onBuddyRead,
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFF8E1)  // 浅黄色背景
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
                                color = Color(0xFFE65100)  // 深橙色标题
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "与书友一起阅读，让阅读更有趣",
                                fontSize = 13.sp,
                                color = Color(0xFFBF360C).copy(alpha = 0.7f)
                            )
                        }
                        // "邀请好友"按钮
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFB74D),  // 橙色按钮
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

                // ── 次要操作行：分享 + 下载 ──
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
                        enabled = !isDownloaded  // 已下载时禁用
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

        // ── AI 书评摘要卡 ──
        ModernCard(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            elevation = CardElevation.Medium
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 标题行：AI 图标 + 渐变色标题 + 展开/折叠按钮 + 重新生成按钮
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
                    // 展开/折叠按钮
                    IconButton(onClick = { aiSummaryExpanded = !aiSummaryExpanded }) {
                        Icon(
                            if (aiSummaryExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    // 重新生成按钮（生成中显示加载动画）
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
                // AI 摘要正文：斜体样式，默认 3 行，展开后无限行
                Text(
                    detail.aiSummary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 26.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = if (aiSummaryExpanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
                // 向 AI 咨询该书
                GradientButton(
                    onClick = onOpenAi,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ) {
                    Text("向 AI 咨询这本书...", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // ── 读者评价区 ──
        if (reviewStats != null && reviewStats.count > 0) {
            // 有评价时展示完整的评价区域
            ModernCard(
                modifier = Modifier.padding(horizontal = 20.dp),
                elevation = CardElevation.Medium
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 标题行
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Star, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            GradientText("读者评价", fontSize = 22.sp, gradientColors = AppGradients.Primary, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(onClick = onWriteReview) { Text("写评价") }
                    }

                    // ── 评分概览 ──
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(String.format("%.1f", reviewStats.avgRating), fontSize = 36.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Column {
                            // 5 星评分展示：实心/空心星
                            Row { repeat(5) { i ->
                                Icon(
                                    if (i < reviewStats.avgRating.toInt()) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                    null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp)
                                )
                            }}
                            Text("${reviewStats.count} 条评价", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // ── 评价列表 ──
                    // 默认显示 2 条，展开后显示全部
                    reviews.take(if (showReviewExpanded) reviews.size else 2).forEach { review ->
                        Column(Modifier.padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // 用户名 + 星级 + 时间
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(review.username, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                repeat(5) { i ->
                                    Icon(if (i < review.rating) Icons.Outlined.Star else Icons.Outlined.StarOutline, null,
                                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                }
                                Spacer(Modifier.weight(1f))
                                Text(review.createdAt, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            // 评价正文
                            if (!review.content.isNullOrBlank()) {
                                Text(review.content, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 22.sp)
                            }
                            // 优点
                            if (!review.pros.isNullOrBlank()) {
                                Text("优点：${review.pros}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            }
                            // 不足
                            if (!review.cons.isNullOrBlank()) {
                                Text("不足：${review.cons}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        }
                    }

                    // 展开/收起按钮（超过 2 条时显示）
                    if (reviews.size > 2) {
                        TextButton(onClick = { showReviewExpanded = !showReviewExpanded }) {
                            Text(if (showReviewExpanded) "收起" else "查看全部 ${reviews.size} 条评价")
                        }
                    }
                }
            }
        } else {
            // 无评价时显示引导卡片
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
    } // CategoryThemed 结束

    // ── 更多操作菜单对话框 ──
    if (showMoreMenu) {
        AlertDialog(
            onDismissRequest = { showMoreMenu = false },
            title = { Text("更多操作") },
            text = {
                Column {
                    // 分享选项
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
                    // 收藏选项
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

/**
 * 元数据项组件
 *
 * 用于展示书籍的评分、读者数、页数等关键数据。
 * 采用大号数值 + 小号标签的垂直布局。
 *
 * @param value 数值文本（如 "4.8"、"1.2万"、"320"）
 * @param label 标签文本（如 "评分"、"读者"、"页数"）
 */
@Composable
private fun MetaItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = FontFamily.Default, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
}
