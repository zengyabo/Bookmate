package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocalFireDepartment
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
                    Box(contentAlignment = Alignment.BottomCenter) {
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
                        // Value label anchored at bottom of bar
                        Text(
                            text = if (pair.second >= 60f) "${(pair.second / 60f).toInt()}h${(pair.second % 60f).toInt()}m" else "${pair.second.toInt()}m",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            maxLines = 1,
                            modifier = Modifier.offset(y = -( (120 * animatedValues[index].value).dp + 2.dp))
                        )
                    }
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
 * 折线图 — 支持触摸显示数据详情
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

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var chartWidth by remember { mutableStateOf(0f) }
    var chartHeight by remember { mutableStateOf(0f) }

    val points = remember(values, chartWidth, chartHeight, minValue, range) {
        if (chartWidth <= 0f || chartHeight <= 0f || values.size < 2) emptyList()
        else {
            val stepX = chartWidth / (values.size - 1)
            val effectiveRange = if (range <= 0f) 1f else range
            values.mapIndexed { index, value ->
                val x = index * stepX
                val y = chartHeight - ((value - minValue) / effectiveRange) * chartHeight * 0.8f - chartHeight * 0.1f
                Offset(x, y)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth().height(250.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(data) {
                    detectTapGestures { tapOffset ->
                        if (points.isEmpty()) return@detectTapGestures
                        val nearest = points.indices.minByOrNull {
                            val dx = points[it].x - tapOffset.x
                            val dy = points[it].y - tapOffset.y
                            dx * dx + dy * dy
                        } ?: return@detectTapGestures
                        val closestPoint = points[nearest]
                        val dist = kotlin.math.sqrt(
                            (closestPoint.x - tapOffset.x) * (closestPoint.x - tapOffset.x) +
                            (closestPoint.y - tapOffset.y) * (closestPoint.y - tapOffset.y)
                        )
                        selectedIndex = if (dist < 60f) {
                            if (selectedIndex == nearest) null else nearest
                        } else {
                            null
                        }
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 40.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                    .onSizeChanged { chartWidth = it.width.toFloat(); chartHeight = it.height.toFloat() }
            ) {
                if (values.size < 2) return@Canvas

                val effectiveRange = if (range <= 0f) 1f else range
                val drawHeight = size.height
                val drawWidth = size.width

                // Draw Y-axis reference lines and labels
                val refValues = listOf(maxValue, (maxValue + minValue) / 2f, minValue)
                val labelColor = lineColor.copy(alpha = 0.5f)
                refValues.forEach { refVal ->
                    val y = drawHeight - ((refVal - minValue) / effectiveRange) * drawHeight * 0.8f - drawHeight * 0.1f
                    // Dotted reference line
                    drawLine(
                        color = lineColor.copy(alpha = 0.1f),
                        start = Offset(0f, y),
                        end = Offset(drawWidth, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                }

                val canvasPoints = values.mapIndexed { index, value ->
                    val x = index * (drawWidth / (values.size - 1))
                    val y = drawHeight - ((value - minValue) / effectiveRange) * drawHeight * 0.8f - drawHeight * 0.1f
                    Offset(x, y)
                }

                val visibleCount = (canvasPoints.size * animatedProgress).toInt()
                val visiblePoints = canvasPoints.take(visibleCount)

                if (visiblePoints.size >= 2) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(visiblePoints[0].x, visiblePoints[0].y)
                        for (i in 1 until visiblePoints.size) {
                            lineTo(visiblePoints[i].x, visiblePoints[i].y)
                        }
                    }

                    val fillPath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(visiblePoints[0].x, drawHeight)
                        visiblePoints.forEach { point ->
                            lineTo(point.x, point.y)
                        }
                        lineTo(visiblePoints.last().x, drawHeight)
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

                    visiblePoints.forEachIndexed { idx, point ->
                        val isSelected = idx == selectedIndex
                        if (isSelected) {
                            drawCircle(
                                color = lineColor.copy(alpha = 0.25f),
                                radius = 14f,
                                center = point
                            )
                            drawLine(
                                color = lineColor.copy(alpha = 0.15f),
                                start = Offset(point.x, 0f),
                                end = Offset(point.x, drawHeight),
                                strokeWidth = 1f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                            )
                        }
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 8f else 5f,
                            center = point
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 5f else 3f,
                            center = point
                        )
                    }
                }
            }

            // Y-axis labels (left side)
            Column(
                modifier = Modifier.fillMaxHeight().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${maxValue.toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Text("${((maxValue + minValue) / 2).toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Text("${minValue.toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }

            // Tooltip
            selectedIndex?.let { idx ->
                if (idx < points.size && points.isNotEmpty()) {
                    val point = points[idx]
                    val (label, value) = data[idx]
                    val tooltipText = "$label  ${value.toInt()}分钟"

                    val xPx = (point.x + 40).toInt()
                    val yPx = (point.y - 48f + 8f).coerceAtLeast(4f).toInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xPx, yPx) }
                            .wrapContentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(lineColor)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .align(Alignment.TopStart)
                    ) {
                        Text(
                            text = tooltipText,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // X-axis labels
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labelStep = if (data.size <= 7) 1 else data.size / 6
            data.forEachIndexed { index, (label, _) ->
                if (index % labelStep == 0 || index == data.size - 1) {
                    Text(
                        text = label.takeLast(5),
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = 1
                    )
                }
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
                    Text(
                        text = if (value >= 60f) "$label  ${(value/60f).toInt()}h${(value%60f).toInt().coerceAtLeast(0)}m ($pct%)"
                               else "$label  ${value.toInt()}m ($pct%)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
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
    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val maxMinutes = dailyMinutes.maxOfOrNull { it.second } ?: 1f
    val hasData = dailyMinutes.any { it.second > 0f }
    val scrollState = rememberScrollState()
    val weeks = remember(dailyMinutes) { dailyMinutes.chunked(7) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!hasData) {
            Box(
                Modifier.fillMaxWidth().height(140.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Outlined.LocalFireDepartment,
                        null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(36.dp)
                    )
                    Text("暂无阅读记录", fontSize = 14.sp, fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("开始阅读后这里会显示阅读热力图", fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
        } else {
            // Single horizontally-scrollable area
            Column(Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(start = 4.dp, end = 4.dp)) {
                // Month labels — evenly spaced across grid width, chronologically ordered
                val months = remember(dailyMinutes) {
                    dailyMinutes.map { it.first.take(7) } // "2026-05"
                        .distinct()
                        .map { it.takeLast(2).trimStart('0') + "月" }
                }
                val gridWidth = ((16.dp + 3.dp) * weeks.size) - 3.dp // total width of all week columns
                Row(Modifier.padding(start = 52.dp + 3.dp).width(gridWidth),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    months.forEach { month ->
                        Text(month, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(4.dp))
                // Grid + day labels in a Row, both use 16dp rows aligned
                Row {
                    // Day labels as first column
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        dayLabels.forEach { label ->
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                modifier = Modifier.width(52.dp).height(16.dp).wrapContentHeight(Alignment.CenterVertically)
                            )
                        }
                    }
                    // Week columns with month boundary dividers
                    weeks.forEachIndexed { idx, week ->
                        if (idx > 0) {
                            val thisMonth = week.firstOrNull()?.first?.take(7) ?: ""
                            val prevMonth = weeks[idx - 1].firstOrNull()?.first?.take(7) ?: ""
                            if (thisMonth != prevMonth) {
                                // Wider gap for month boundaries
                                Spacer(Modifier.width(8.dp))
                            } else {
                                Spacer(Modifier.width(3.dp))
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            week.forEach { (_, minutes) ->
                                val intensity = if (maxMinutes > 0f) (minutes / maxMinutes).coerceIn(0f, 1f) else 0f
                                val color = when {
                                    minutes <= 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    intensity < 0.25f -> accentColor.copy(alpha = 0.25f)
                                    intensity < 0.50f -> accentColor.copy(alpha = 0.50f)
                                    intensity < 0.75f -> accentColor.copy(alpha = 0.75f)
                                    else -> accentColor
                                }
                                Box(
                                    Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(color)
                                )
                            }
                            repeat(7 - week.size) {
                                Spacer(Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Legend
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("少", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Spacer(Modifier.width(4.dp))
                listOf(0.25f, 0.50f, 0.75f, 1f).forEach { alpha ->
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
