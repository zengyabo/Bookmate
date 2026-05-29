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
    val totalMinutes = stats?.totalMinutesRead ?: 0
    val totalPages = stats?.totalPagesRead ?: 0
    val totalBooks = stats?.totalBooksRead ?: 0
    val currentStreak = stats?.currentStreak ?: 0
    val longestStreak = stats?.longestStreak ?: 0

    val hours = totalMinutes / 60
    val remainMinutes = totalMinutes % 60
    val wordsEstimate = if (totalPages > 0) (totalPages * 500L) else 0L

    // Tap-to-reveal states — each section independently decrypted
    var overviewRevealed by remember { mutableStateOf(false) }
    var weeklyRevealed by remember { mutableStateOf(false) }
    var categoryRevealed by remember { mutableStateOf(false) }
    var periodRevealed by remember { mutableStateOf(false) }
    var trendRevealed by remember { mutableStateOf(false) }
    var heatmapRevealed by remember { mutableStateOf(false) }
    var dailyRevealed by remember { mutableStateOf(false) }

    // One-tap reveal all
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

    val heatmapData = remember(dailyData) {
        if (dailyData.isNotEmpty()) dailyData.map { it.date to it.minutes.toFloat() }
        else emptyList()
    }

    val weekly = remember(dailyData) {
        if (dailyData.isNotEmpty()) {
            val last7 = dailyData.takeLast(7)
            last7.map { d -> d.date.takeLast(5) to d.minutes.toFloat() }
        } else {
            listOf("周一" to 0f, "周二" to 0f, "周三" to 0f, "周四" to 0f, "周五" to 0f, "周六" to 0f, "周日" to 0f)
        }
    }

    val trendData = remember(dailyData) {
        // Show last 30 days of daily reading data (including zeros)
        // Re-sample to ~15 evenly spaced points for readability
        val recent = dailyData.takeLast(30)
        if (recent.size <= 15) {
            recent.map { it.date.takeLast(5) to it.minutes.toFloat() }
        } else {
            // Sample every other day to keep ~15 data points
            val step = recent.size / 15
            recent.filterIndexed { i, _ -> i % step == 0 || i == recent.size - 1 }
                .map { it.date.takeLast(5) to it.minutes.toFloat() }
        }
    }

    val catPieData = remember(categoryData) {
        categoryData.map { it.date to it.minutes.toFloat() }
    }

    val periodChartData = remember(periodData) {
        periodData.map { it.date to it.minutes.toFloat() }
    }

    val dailyDetail = remember(dailyData) {
        dailyData.filter { it.minutes > 0 }.takeLast(14).reversed()
    }

    val highlightTitle = when (type) {
        "阅读时间" -> "阅读时长分析"
        "阅读书籍" -> "阅读书籍分析"
        "字数" -> "阅读字数分析"
        else -> "统计详情"
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── 概览卡片 ──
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

            // ── 7天柱状图 ──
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

            // ── 类别分布 ──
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

            // ── 时段分析 ──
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
                                barColor = Color(0xFFFF9800)
                            )
                        } else {
                            EmptyHint("暂无时段数据")
                        }
                    }
                }
            }

            // ── 活跃度趋势 ──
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

            // ── 阅读热力图 ──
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

            // ── 每日明细 ──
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

            // ── 类型专属卡片 ──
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

// ── Warm-themed reveal card ──

@Composable
private fun RevealCard(
    revealed: Boolean,
    onReveal: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    content: @Composable () -> Unit
) {
    val borderAlpha by animateFloatAsState(
        targetValue = if (revealed) 0.3f else 0.08f,
        animationSpec = tween(400),
        label = "borderA"
    )

    val scanOffset by rememberInfiniteTransition(label = "scan").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "scanY"
    )

    // Capture theme colors for use in non-composable draw lambdas
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

    ModernCard(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (revealed) {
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
                // Header row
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

                if (revealed) {
                    content()
                }
            }

            // Reveal overlay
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
                        // Scanning line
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

@Composable
private fun StatValue(
    value: String,
    unit: String,
    accentColor: Color
) {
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

private fun formatNumber(n: Long): String {
    return when {
        n >= 10000 -> "${n / 10000}.${(n % 10000) / 1000}万"
        n >= 1000 -> "${n / 1000}.${(n % 1000) / 100}k"
        else -> n.toString()
    }
}
