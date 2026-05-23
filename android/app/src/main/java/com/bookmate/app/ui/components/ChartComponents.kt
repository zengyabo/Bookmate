package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 2026 环形进度图 - 用于阅读统计
 */
@Composable
fun CircularProgressChart(
    progress: Float,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 12f,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    progressColor: Color = MaterialTheme.colorScheme.primary,
    label: String = ""
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "circularProgress"
    )
    
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val topLeft = Offset(
                (size.width - diameter) / 2,
                (size.height - diameter) / 2
            )
            
            drawArc(
                color = backgroundColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${(progress * 100).toInt()}%",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 2026 柱状图 - 用于阅读时长统计
 */
@Composable
fun BarChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    maxValue: Float = data.maxOfOrNull { it.second } ?: 1f,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    val animatedValues = remember { List(data.size) { Animatable(0f) } }
    val safeMaxValue = maxValue.takeIf { it > 0f } ?: 1f
    
    LaunchedEffect(data, safeMaxValue) {
        data.forEachIndexed { index, pair ->
            val normalized = (pair.second / safeMaxValue).coerceIn(0f, 1f)
            animatedValues[index].animateTo(
                targetValue = normalized,
                animationSpec = tween(800 + index * 100)
            )
        }
    }
    
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEachIndexed { index, pair ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height((120 * animatedValues[index].value).dp)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        barColor,
                                        barColor.copy(alpha = 0.6f)
                                    )
                                )
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = pair.first,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * 2026 折线图 - 用于阅读趋势
 */
@Composable
fun LineChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    fillColor: List<Color> = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
) {
    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(1200),
        label = "lineChartProgress"
    )
    
    val values = data.map { it.second }
    val maxValue = values.maxOrNull() ?: 1f
    val minValue = values.minOrNull() ?: 0f
    val range = maxValue - minValue
    
    val surfaceColor = MaterialTheme.colorScheme.surface
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
    ) {
        if (values.size < 2) return@Canvas

        val width = size.width
        val height = size.height
        val stepX = width / (values.size - 1)

        val points = values.mapIndexed { index, value ->
            val x = index * stepX
            val y = height - ((value - minValue) / range) * height * 0.8f - height * 0.1f
            Offset(x, y)
        }

        val visibleCount = (points.size * animatedProgress).toInt()
        val visiblePoints = points.take(visibleCount)

        if (visiblePoints.size >= 2) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(visiblePoints[0].x, visiblePoints[0].y)
                for (i in 1 until visiblePoints.size) {
                    lineTo(visiblePoints[i].x, visiblePoints[i].y)
                }
            }

            val fillPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(visiblePoints[0].x, height)
                visiblePoints.forEach { point ->
                    lineTo(point.x, point.y)
                }
                lineTo(visiblePoints.last().x, height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(fillColor)
            )

            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3f, cap = StrokeCap.Round)
            )

            visiblePoints.forEach { point ->
                drawCircle(
                    color = surfaceColor,
                    radius = 6f,
                    center = point
                )
                drawCircle(
                    color = lineColor,
                    radius = 4f,
                    center = point
                )
            }
        }
    }
}

/**
 * 2026 统计卡片
 */
@Composable
fun StatCard(
    title: String,
    value: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    trend: String? = null,
    trendUp: Boolean = true
) {
    ModernCard(
        modifier = modifier,
        elevation = CardElevation.Small
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon()
                if (trend != null) {
                    Text(
                        text = trend,
                        fontSize = 12.sp,
                        color = if (trendUp) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 环形饼图 — 用于阅读类别分布
 */
@Composable
fun PieChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    size: Float = 180f
) {
    val total = data.sumOf { it.second.toDouble() }.toFloat()
    if (total <= 0f) {
        Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val colors = listOf(
        Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
        Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF00BCD4),
        Color(0xFFFF5722), Color(0xFF607D8B), Color(0xFF795548),
        Color(0xFFCDDC39)
    )

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(size.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                var sweep = -90f
                data.forEachIndexed { index, (_, value) ->
                    val angle = (value / total) * 360f
                    drawArc(
                        color = colors[index % colors.size],
                        startAngle = sweep,
                        sweepAngle = angle,
                        useCenter = true,
                        size = this.size,
                        style = androidx.compose.ui.graphics.drawscope.Fill
                    )
                    sweep += angle
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            data.forEachIndexed { index, (label, value) ->
                val pct = ((value / total) * 100).toInt()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors[index % colors.size])
                    )
                    Text("$label ($pct%)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
        }
    }
}

/**
 * GitHub-style reading heatmap — 7×N grid showing daily reading activity.
 * Each cell's intensity reflects minutes read that day.
 */
@Composable
fun ReadingHeatmap(
    dailyMinutes: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val dayLabels = listOf("一", "三", "五", "日")
    val maxMinutes = dailyMinutes.maxOfOrNull { it.second } ?: 1f

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (dailyMinutes.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                dailyMinutes.map { it.first.take(7) }
                    .distinct()
                    .take(6)
                    .forEach { month ->
                        Text(
                            month.takeLast(2) + "月",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
            }
        }

        Row {
            Column(
                Modifier.padding(top = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                dayLabels.forEach { label ->
                    Text(
                        label,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            val weeks = dailyMinutes.chunked(7)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                weeks.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        week.forEach { (_, minutes) ->
                            val intensity = if (maxMinutes > 0f) (minutes / maxMinutes).coerceIn(0f, 1f) else 0f
                            val color = when {
                                minutes <= 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                intensity < 0.25f -> accentColor.copy(alpha = 0.18f)
                                intensity < 0.50f -> accentColor.copy(alpha = 0.35f)
                                intensity < 0.75f -> accentColor.copy(alpha = 0.60f)
                                else -> accentColor.copy(alpha = 0.88f)
                            }
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(color)
                            )
                        }
                        repeat(7 - week.size) {
                            Spacer(Modifier.size(14.dp))
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("少", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            Spacer(Modifier.width(4.dp))
            listOf(0.18f, 0.35f, 0.60f, 0.88f).forEach { alpha ->
                Box(
                    Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accentColor.copy(alpha = alpha))
                )
                Spacer(Modifier.width(3.dp))
            }
            Text("多", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}

/**
 * Shareable achievement badge — a card suitable for screenshot sharing.
 */
@Composable
fun AchievementShareCard(
    achievementName: String,
    achievementDesc: String,
    categoryIcon: String,
    unlockedDate: String,
    totalBooks: Int,
    totalMinutes: Long,
    modifier: Modifier = Modifier
) {
    val hours = totalMinutes / 60
    val mins = totalMinutes % 60

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    when (categoryIcon) {
                        "入门" -> "🚀"
                        "阅读" -> "📚"
                        "互动" -> "✍️"
                        "社交" -> "👥"
                        "毅力" -> "🔥"
                        "探索" -> "🔍"
                        else -> "⭐"
                    },
                    fontSize = 32.sp
                )
            }

            GradientText(
                text = achievementName,
                fontSize = 24.sp,
                gradientColors = listOf(MaterialTheme.colorScheme.primary),
                fontWeight = FontWeight.Bold
            )

            Text(
                achievementDesc,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )

            Text(
                "达成于 $unlockedDate",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${totalBooks}本",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("已读", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${hours}h${mins}m",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("阅读时长", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Text(
                "来自 Bookmate · 以书会友",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}
