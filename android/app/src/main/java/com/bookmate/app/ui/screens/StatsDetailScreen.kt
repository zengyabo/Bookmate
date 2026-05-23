package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.ReadingStatsDto
import com.bookmate.app.data.remote.DailyReadingItem
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.components.CardElevation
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

    val heatmapData = remember(dailyData) {
        if (dailyData.isNotEmpty()) dailyData.map { it.date to it.minutes.toFloat() }
        else emptyList()
    }

    // Weekly aggregation
    val weekly = remember(dailyData) {
        if (dailyData.isNotEmpty()) {
            val last7 = dailyData.takeLast(7)
            last7.map { d -> d.date.takeLast(5) to d.minutes.toFloat() }
        } else {
            listOf("周一" to 0f, "周二" to 0f, "周三" to 0f, "周四" to 0f, "周五" to 0f, "周六" to 0f, "周日" to 0f)
        }
    }

    // Monthly trend
    val monthlyTrend = remember(dailyData) {
        if (dailyData.size >= 7) {
            val weeks = dailyData.chunked(7)
            weeks.takeLast(4).mapIndexed { i, week -> "第${i + 1}周" to week.sumOf { it.minutes }.toFloat() }
        } else {
            listOf("第1周" to 0f, "第2周" to 0f, "第3周" to 0f, "第4周" to 0f)
        }
    }

    // Category pie chart data
    val catPieData = remember(categoryData) {
        categoryData.map { it.date to it.minutes.toFloat() }
    }

    // Time period data
    val periodChartData = remember(periodData) {
        periodData.map { it.date to it.minutes.toFloat() }
    }

    // Recent daily detail (last 14 days with actual reading)
    val dailyDetail = remember(dailyData) {
        dailyData.filter { it.minutes > 0 }.takeLast(14).reversed()
    }

    val highlightTitle = when (type) {
        "阅读时间" -> "阅读时长分析"
        "阅读书籍" -> "阅读书籍分析"
        "字数" -> "阅读字数分析"
        else -> "统计详情"
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("${type}详情") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Overview card
            item {
                ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Medium) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                when (type) {
                                    "阅读时间" -> Icons.Outlined.Timer
                                    "阅读书籍" -> Icons.Outlined.AutoStories
                                    "字数" -> Icons.Outlined.Description
                                    else -> Icons.Outlined.Insights
                                },
                                null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            GradientText(
                                text = highlightTitle,
                                fontSize = 18.sp,
                                gradientColors = AppGradients.Primary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        when (type) {
                            "阅读时间" -> {
                                Text("累计阅读时长：${hours}小时${remainMinutes}分钟", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("连续阅读天数：${currentStreak}天", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("最长连续记录：${longestStreak}天", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            "阅读书籍" -> {
                                Text("累计阅读书籍：${totalBooks}本", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("累计阅读页数：${totalPages}页", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("连续阅读天数：${currentStreak}天", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            "字数" -> {
                                Text("估算阅读字数：${formatNumber(wordsEstimate)}字", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text("累计阅读时长：${hours}小时${remainMinutes}分钟", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            else -> {
                                Text("累计阅读时长：${hours}小时${remainMinutes}分钟", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("累计阅读页数：${totalPages}页", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("累计阅读书籍：${totalBooks}本", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            // Weekly bar chart
            item {
                ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("最近7天阅读时长（分钟）", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (weekly.any { it.second > 0f }) {
                            BarChart(data = weekly, modifier = Modifier.height(180.dp), barColor = MaterialTheme.colorScheme.primary)
                        } else {
                            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.BarChart, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("最近7天暂无阅读数据", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Category distribution — PIE CHART
            if (catPieData.isNotEmpty()) {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("阅读类别分布", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            PieChart(data = catPieData, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            // Time period analysis
            if (periodChartData.isNotEmpty()) {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("阅读时段分析", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            if (totalMinutes > 0) {
                                BarChart(data = periodChartData, modifier = Modifier.height(150.dp), barColor = Color(0xFFFF9800))
                            } else {
                                Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                                    Text("暂无时段数据", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Monthly trend
            item {
                ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("阅读活跃度趋势", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (monthlyTrend.any { it.second > 0f }) {
                            LineChart(
                                data = monthlyTrend,
                                modifier = Modifier.height(180.dp),
                                lineColor = MaterialTheme.colorScheme.primary,
                                fillColor = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                )
                            )
                        } else {
                            Box(Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.AutoMirrored.Outlined.ShowChart, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                                    Spacer(Modifier.height(8.dp))
                                    Text("最近暂无活跃趋势数据", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Reading heatmap
            if (heatmapData.isNotEmpty() && type != "阅读书籍") {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("阅读热力图", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            ReadingHeatmap(
                                dailyMinutes = heatmapData,
                                modifier = Modifier.fillMaxWidth(),
                                accentColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Daily detail list
            if (dailyDetail.isNotEmpty()) {
                item {
                    Text("每日阅读明细", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                items(dailyDetail) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CalendarToday, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(8.dp))
                                Text(item.date, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Timer, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text("${item.minutes}分钟", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // Book count card — only for 阅读书籍
            if (type == "阅读书籍") {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("阅读成就", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${totalBooks}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("阅读书籍", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${currentStreak}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("连续天数", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${longestStreak}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("最长记录", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Time breakdown — only for 阅读时间
            if (type == "阅读时间") {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("时长概览", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${hours}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("小时", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${remainMinutes}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("分钟", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${currentStreak}", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("连续天数", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Word estimate — only for 字数
            if (type == "字数") {
                item {
                    ModernCard(modifier = Modifier.fillMaxWidth(), elevation = CardElevation.Small) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("字数估算", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("基于每页约500字的估算", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Text("${formatNumber(wordsEstimate)}字", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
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
