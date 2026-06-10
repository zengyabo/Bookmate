/**
 * 阅读统计详情屏幕
 *
 * 该文件定义了 BookMate 应用中"阅读统计详情"功能的 UI 组件。
 * 根据统计类型（阅读时间/阅读书籍/字数）展示不同的数据可视化面板，
 * 包括数据概览、7天柱状图、类别分布饼图、时段分析、活跃趋势折线图、
 * 阅读热力图和每日明细。每个分析模块以"揭示卡片"形式呈现，
 * 初始为模糊状态，点击后显示具体数据（支持一键全部显示/隐藏）。
 *
 * 主要组件包括：
 * - StatsDetailScreen: 统计详情主屏幕
 * - RevealCard: 可揭示/隐藏的数据卡片（含扫描线动画）
 * - StatValue: 单个统计数值展示
 * - EmptyHint: 无数据时的提示
 * - formatNumber: 大数字格式化（万/k）
 */
package com.bookmate.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.ReadingStatsDto
import com.bookmate.app.data.remote.DailyReadingItem
import com.bookmate.app.ui.components.CardElevation
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.theme.AppGradients

/**
 * 阅读统计详情主屏幕
 *
 * 根据统计类型展示对应的分析面板。支持多个独立的"揭示卡片"，
 * 每张卡片初始为模糊状态，点击后显示具体数据。
 * 顶栏提供"全部显示/全部隐藏"按钮，可一键展开/折叠所有卡片。
 *
 * @param type 统计类型："阅读时间"、"阅读书籍"、"字数"等
 * @param stats 阅读统计数据汇总
 * @param onBack 返回回调
 * @param dailyData 每日阅读数据（用于热力图、趋势图等）
 * @param categoryData 阅读类别分布数据
 * @param periodData 阅读时段分布数据
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsDetailScreen(
    type: String,
    stats: ReadingStatsDto? = null,
    onBack: () -> Unit,
    dailyData: List<DailyReadingItem> = emptyList(),
    categoryData: List<DailyReadingItem> = emptyList(),
    periodData: List<DailyReadingItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    // 从 stats 中提取基础统计值
    val totalMinutes = stats?.totalMinutesRead ?: 0
    val totalPages = stats?.totalPagesRead ?: 0
    val totalBooks = stats?.totalBooksRead ?: 0
    val currentStreak = stats?.currentStreak ?: 0
    val longestStreak = stats?.longestStreak ?: 0

    val hours = totalMinutes / 60
    val remainMinutes = totalMinutes % 60
    // 估算阅读字数：每页约500字
    val wordsEstimate = if (totalPages > 0) (totalPages * 500L) else 0L

    // 各板块独立的揭示状态（点击显示/隐藏）
    var overviewRevealed by remember { mutableStateOf(false) }
    var weeklyRevealed by remember { mutableStateOf(false) }
    var categoryRevealed by remember { mutableStateOf(false) }
    var periodRevealed by remember { mutableStateOf(false) }
    var trendRevealed by remember { mutableStateOf(false) }
    var heatmapRevealed by remember { mutableStateOf(false) }
    var dailyRevealed by remember { mutableStateOf(false) }

    // 一键全部显示/隐藏：使用 LaunchedEffect 逐个延迟揭示，形成动画效果
    var allRevealed by remember { mutableStateOf(false) }
    LaunchedEffect(allRevealed) {
        if (allRevealed) {
            overviewRevealed = true
            kotlinx.coroutines.delay(120)
            weeklyRevealed = true
            kotlinx.coroutines.delay(120)
            categoryRevealed = true
            kotlinx.coroutines.delay(120)
            periodRevealed = true
            kotlinx.coroutines.delay(120)
            trendRevealed = true
            kotlinx.coroutines.delay(120)
            heatmapRevealed = true
            kotlinx.coroutines.delay(120)
            dailyRevealed = true
        }
    }

    // 热力图数据：从 dailyData 提取 (日期, 分钟) 对
    val heatmapData = remember(dailyData) {
        if (dailyData.isNotEmpty()) dailyData.map { it.date to it.minutes.toFloat() }
        else emptyList()
    }

    // 最近7天数据：取后7条用于柱状图（若无数据则用占位值）
    val weekly = remember(dailyData) {
        if (dailyData.isNotEmpty()) {
            val last7 = dailyData.takeLast(7)
            last7.map { d -> d.date.takeLast(5) to d.minutes.toFloat() }
        } else {
            listOf("周一" to 0f, "周二" to 0f, "周三" to 0f, "周四" to 0f, "周五" to 0f, "周六" to 0f, "周日" to 0f)
        }
    }

    // 近30天趋势数据：取后30条，采样约15个点以保证可读性
    val trendData = remember(dailyData) {
        val recent = dailyData.takeLast(30)
        if (recent.size <= 15) {
            recent.map { it.date.takeLast(5) to it.minutes.toFloat() }
        } else {
            // 每隔 step 个取一个点
            val step = recent.size / 15
            recent.filterIndexed { i, _ -> i % step == 0 || i == recent.size - 1 }
                .map { it.date.takeLast(5) to it.minutes.toFloat() }
        }
    }

    // 类别分布数据（用于饼图）
    val catPieData = remember(categoryData) {
        categoryData.map { it.date to it.minutes.toFloat() }
    }

    // 时段分布数据（用于柱状图）
    val periodChartData = remember(periodData) {
        periodData.map { it.date to it.minutes.toFloat() }
    }

    // 每日明细：过滤掉0分钟的数据，取最近14条，倒序
    val dailyDetail = remember(dailyData) {
        dailyData.filter { it.minutes > 0 }.takeLast(14).reversed()
    }

    // 根据统计类型确定概览卡片标题
    val highlightTitle = when (type) {
        "阅读时间" -> "阅读时长分析"
        "阅读书籍" -> "阅读书籍分析"
        "字数" -> "阅读字数分析"
        else -> "统计详情"
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏：标题 + 全部显示/隐藏按钮
        TopAppBar(
            title = { Text(type + "详情", color = MaterialTheme.colorScheme.onSurface) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            actions = {
                TextButton(onClick = { allRevealed = !allRevealed }) {
                    Icon(
                        if (allRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (allRevealed) "全部隐藏" else "全部显示",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        // 统计面板列表
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 概览卡片：根据类型展示不同的统计数值
            item {
                RevealCard(
                    revealed = overviewRevealed,
                    onReveal = { overviewRevealed = true },
                    label = highlightTitle,
                    icon = when (type) {
                        "阅读时间" -> Icons.Outlined.Timer
                        "阅读书籍" -> Icons.Outlined.AutoStories
                        "字数" -> Icons.Outlined.Description
                        else -> Icons.Outlined.Insights
                    }
                ) {
                    when (type) {
                        "阅读时间" -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue("$hours", "小时", MaterialTheme.colorScheme.primary)
                                StatValue("$remainMinutes", "分钟", MaterialTheme.colorScheme.primary)
                                StatValue("$currentStreak", "连续天数", MaterialTheme.colorScheme.secondary)
                                StatValue("$longestStreak", "最长记录", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        "阅读书籍" -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue("$totalBooks", "阅读书籍", MaterialTheme.colorScheme.primary)
                                StatValue("$totalPages", "阅读页数", MaterialTheme.colorScheme.secondary)
                                StatValue("$currentStreak", "连续天数", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        "字数" -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue(formatNumber(wordsEstimate), "估算字数", MaterialTheme.colorScheme.primary)
                                StatValue("$hours", "小时", MaterialTheme.colorScheme.secondary)
                                StatValue("${remainMinutes}", "分钟", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                        else -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue("${hours}h${remainMinutes}m", "时长", MaterialTheme.colorScheme.primary)
                                StatValue("$totalPages", "页数", MaterialTheme.colorScheme.secondary)
                                StatValue("$totalBooks", "书籍", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }

            // 7天柱状图：最近7天每日阅读时长
            item {
                RevealCard(
                    revealed = weeklyRevealed,
                    onReveal = { weeklyRevealed = true },
                    label = "最近7天阅读时长（分钟）",
                    icon = Icons.Outlined.BarChart
                ) {
                    if (weekly.any { it.second > 0f }) {
                        BarChart(
                            data = weekly,
                            modifier = Modifier.height(180.dp),
                            barColor = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        EmptyHint("最近7天暂无阅读数据")
                    }
                }
            }

            // 类别分布饼图：仅在数据非空时显示
            if (catPieData.isNotEmpty()) {
                item {
                    RevealCard(
                        revealed = categoryRevealed,
                        onReveal = { categoryRevealed = true },
                        label = "阅读类别分布",
                        icon = Icons.Outlined.PieChart
                    ) {
                        PieChart(data = catPieData, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // 时段分析柱状图：不同时段的阅读时长
            if (periodChartData.isNotEmpty()) {
                item {
                    RevealCard(
                        revealed = periodRevealed,
                        onReveal = { periodRevealed = true },
                        label = "阅读时段分析",
                        icon = Icons.Outlined.Schedule
                    ) {
                        if (totalMinutes > 0) {
                            BarChart(
                                data = periodChartData,
                                modifier = Modifier.height(140.dp),
                                barColor = Color(0xFFFF9800) // 橙色
                            )
                        } else {
                            EmptyHint("暂无时段数据")
                        }
                    }
                }
            }

            // 活跃度趋势折线图：近30天阅读时长变化
            item {
                RevealCard(
                    revealed = trendRevealed,
                    onReveal = { trendRevealed = true },
                    label = "阅读活跃度趋势（近30天）",
                    icon = Icons.AutoMirrored.Outlined.ShowChart
                ) {
                    if (trendData.isNotEmpty()) {
                        LineChart(
                            data = trendData,
                            modifier = Modifier.height(200.dp),
                            lineColor = MaterialTheme.colorScheme.primary,
                            fillColor = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                            )
                        )
                    } else {
                        EmptyHint("暂无活跃趋势数据")
                    }
                }
            }

            // 阅读热力图：仅在非"阅读书籍"类型且数据非空时显示
            if (heatmapData.isNotEmpty() && type != "阅读书籍") {
                item {
                    RevealCard(
                        revealed = heatmapRevealed,
                        onReveal = { heatmapRevealed = true },
                        label = "阅读热力图",
                        icon = Icons.Outlined.GridView
                    ) {
                        ReadingHeatmap(
                            dailyMinutes = heatmapData,
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 每日明细列表：最近14天有阅读记录的日期和时长
            if (dailyDetail.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ListAlt, null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "每日阅读明细",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "轻触查看",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                }
                item {
                    RevealCard(
                        revealed = dailyRevealed,
                        onReveal = { dailyRevealed = true },
                        label = "每日明细",
                        icon = Icons.Outlined.CalendarMonth
                    ) {
                        Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (dailyRevealed) {
                                // 已揭示：显示实际数据行
                                dailyDetail.forEach { item ->
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.CalendarToday, null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                item.date,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Timer, null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "${item.minutes}分钟",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            } else {
                                // 未揭示：显示占位骨架行（灰色矩形）
                                repeat(5) {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            Modifier
                                                .width(80.dp)
                                                .height(12.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                        Box(
                                            Modifier
                                                .width(40.dp)
                                                .height(12.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 类型专属卡片：根据统计类型在底部追加额外数据
            when (type) {
                "阅读书籍" -> {
                    item {
                        RevealCard(
                            revealed = overviewRevealed,
                            onReveal = { overviewRevealed = true },
                            label = "阅读成就",
                            icon = Icons.Outlined.EmojiEvents
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue("$totalBooks", "阅读书籍", MaterialTheme.colorScheme.primary)
                                StatValue("$currentStreak", "连续天数", MaterialTheme.colorScheme.secondary)
                                StatValue("$longestStreak", "最长记录", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
                "阅读时间" -> {
                    item {
                        RevealCard(
                            revealed = overviewRevealed,
                            onReveal = { overviewRevealed = true },
                            label = "时长概览",
                            icon = Icons.Outlined.Timer
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                StatValue("$hours", "小时", MaterialTheme.colorScheme.primary)
                                StatValue("$remainMinutes", "分钟", MaterialTheme.colorScheme.secondary)
                                StatValue("$currentStreak", "连续天数", MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
                "字数" -> {
                    item {
                        RevealCard(
                            revealed = overviewRevealed,
                            onReveal = { overviewRevealed = true },
                            label = "字数估算",
                            icon = Icons.Outlined.Description
                        ) {
                            Column(
                                Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "基于每页约500字的估算",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "${formatNumber(wordsEstimate)}字",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

// ── 揭示卡片组件 ──

/**
 * 可揭示/隐藏的数据卡片
 *
 * 初始状态为模糊遮罩，显示扫描线动画和"轻触显示数据"提示。
 * 点击后揭示内容，边框出现动画过渡效果。
 * 揭示后的内容由 content 参数决定。
 *
 * @param revealed 是否已揭示
 * @param onReveal 点击揭示的回调
 * @param label 卡片标题
 * @param modifier 应用于卡片的 Modifier
 * @param icon 标题左侧图标（可选）
 * @param content 揭示后显示的内容 Composable
 */
@Composable
private fun RevealCard(
    revealed: Boolean,
    onReveal: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    // 边框透明度动画：揭示后从 0.08 渐变到 0.3
    val borderAlpha by animateFloatAsState(
        targetValue = if (revealed) 0.3f else 0.08f,
        animationSpec = tween(400),
        label = "borderA"
    )

    // 扫描线动画：Y 方向循环移动（未揭示时显示）
    val scanOffset by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "scanY"
    )

    // 捕获主题色用于非 Composable 的 draw 回调
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    ModernCard(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (revealed) {
                    // 揭示后绘制带颜色的边框
                    drawRoundRect(
                        color = primaryColor.copy(alpha = borderAlpha),
                        cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
            .clickable { if (!revealed) onReveal() },
        elevation = CardElevation.Small
    ) {
        Box {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // 标题行：图标 + 标签
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            icon, null,
                            tint = primaryColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = onSurfaceColor
                    )
                }

                // 揭示后显示具体内容
                if (revealed) {
                    content()
                }
            }

            // 未揭示遮罩层：半透明背景 + 扫描线 + 提示文字
            if (!revealed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(surfaceColor.copy(alpha = 0.88f))
                        .clickable { onReveal() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 扫描线动画
                        Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                            val y = scanOffset * size.height
                            drawLine(
                                color = primaryColor.copy(alpha = 0.15f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.5f
                            )
                        }
                        Text(
                            "轻触显示数据",
                            fontSize = 12.sp,
                            color = onSurfaceVariantColor.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 单行统计数值展示组件
 *
 * 大字号显示数值（带渐入动画），下方小字显示单位。
 *
 * @param value 数值字符串
 * @param unit 单位标签（如"小时"、"本书"）
 * @param accentColor 数值的强调色
 */
@Composable
private fun StatValue(
    value: String,
    unit: String,
    accentColor: Color
) {
    // 渐入动画：从透明到不透明
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(500),
        label = "statAlpha"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer(alpha = alpha)
    ) {
        Text(
            text = value,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
        Text(
            unit,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 空数据提示组件
 *
 * 居中显示信息图标和提示文字。
 *
 * @param text 提示文字
 */
@Composable
private fun EmptyHint(text: String) {
    Box(
        Modifier.fillMaxWidth().height(120.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Outlined.Info, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(32.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
    }
}

/**
 * 大数字格式化工具
 *
 * 将数字转换为更易读的格式：
 * - >= 10000: "X.X万"
 * - >= 1000: "X.Xk"
 * - 否则: 原始数字
 *
 * @param n 待格式化的数字
 * @return 格式化后的字符串
 */
private fun formatNumber(n: Long): String {
    return when {
        n >= 10000 -> "${n / 10000}.${(n % 10000) / 1000}万"
        n >= 1000 -> "${n / 1000}.${(n % 1000) / 100}k"
        else -> n.toString()
    }
}
