/**
 * ChartComponents.kt — BookMate 社交阅读平台
 *
 * 本文件包含所有图表和数据统计相关的 Composable 组件，涵盖：
 * - 环形进度图 (CircularProgressChart)：显示阅读进度百分比
 * - 柱状图 (BarChart)：展示阅读时长统计，带动画效果的柱状上升
 * - 折线图 (LineChart)：展示阅读趋势，支持触摸交互查看数据详情
 * - 统计卡片 (StatCard)：展示单个统计指标（数值、趋势、标题）
 * - 饼图 (PieChart)：展示阅读类别分布
 * - 阅读热力图 (ReadingHeatmap)：GitHub 风格的 7xN 网格，展示每日阅读活跃度
 * - 成就分享卡片 (AchievementShareCard)：可截图分享的成就展示卡片
 *
 * 所有图表均使用 Canvas 绘制，配合 Compose 动画 API 实现流畅的过渡效果。
 */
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
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 环形进度图组件
 *
 * 使用 Canvas 绘制一个圆弧形进度条，内部居中显示百分比和标签。
 * 进度值从 0 到 1 之间，动画过渡时间为 1 秒（FastOutSlowInEasing 缓动）。
 *
 * @param progress 当前进度值（0f ~ 1f）
 * @param modifier 应用于容器的 Modifier
 * @param strokeWidth 圆弧线条宽度（像素），默认 12f
 * @param backgroundColor 未填充部分的背景色，默认主题 surfaceVariant
 * @param progressColor 已填充部分的颜色，默认主题主色
 * @param label 进度条下方的说明标签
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
    // 进度动画：平滑过渡到目标进度值
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(1000, easing = FastOutSlowInEasing),
        label = "circularProgress"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // 使用 Canvas 绘制环形进度
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension // 取宽高中较小值作为直径
            // 计算左上角坐标使其居中
            val topLeft = Offset(
                (size.width - diameter) / 2,
                (size.height - diameter) / 2
            )

            // 绘制背景圆环（灰色底环）
            drawArc(
                color = backgroundColor,
                startAngle = -90f,    // 从顶部开始（12点钟方向）
                sweepAngle = 360f,     // 完整圆环
                useCenter = false,     // 不填充圆心
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round) // 圆头端点
            )

            // 绘制进度圆环（彩色进度弧）
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress, // 根据进度决定弧度
                useCenter = false,
                topLeft = topLeft,
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }

        // 居中显示百分比和标签
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${(progress * 100).toInt()}%", // 百分比整数显示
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
 * 柱状图组件
 *
 * 展示多组数据的柱状图表，支持动画柱状上升效果。
 * 每个柱子有垂直渐变填充，顶部显示数值标签。
 * 数值超过 60 时以 "XhYm" 格式显示（如 "1h30m"），否则以 "Xm" 格式显示。
 *
 * @param data 数据列表，每项为 (标签, 数值) 的键值对
 * @param modifier 应用于容器的 Modifier
 * @param maxValue 手动指定最大值，默认为数据中的最大值
 * @param barColor 柱子颜色，默认主题主色
 */
@Composable
fun BarChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    maxValue: Float = data.maxOfOrNull { it.second } ?: 1f,
    barColor: Color = MaterialTheme.colorScheme.primary
) {
    // 每根柱子独立的动画控制器
    val animatedValues = remember { List(data.size) { Animatable(0f) } }
    // 安全的最大值：防止除零错误
    val safeMaxValue = maxValue.takeIf { it > 0f } ?: 1f

    // 数据变化时，触发柱子上涨动画（每根柱子延迟 100ms 依次启动）
    LaunchedEffect(data, safeMaxValue) {
        data.forEachIndexed { index, pair ->
            val normalized = (pair.second / safeMaxValue).coerceIn(0f, 1f)
            animatedValues[index].animateTo(
                targetValue = normalized,
                animationSpec = tween(800 + index * 100) // 错开动画时间，营造依次上升的效果
            )
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp), // 图表高度
            horizontalArrangement = Arrangement.SpaceEvenly, // 柱子均匀分布
            verticalAlignment = Alignment.Bottom // 柱子底部对齐
        ) {
            data.forEachIndexed { index, pair ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.BottomCenter) {
                        // 柱子本身：使用垂直渐变填充
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.6f) // 柱子宽度为可用空间的 60%
                                .height((120 * animatedValues[index].value).dp) // 动画高度
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)) // 顶部圆角
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            barColor,
                                            barColor.copy(alpha = 0.6f) // 底部渐淡
                                        )
                                    )
                                )
                        )
                        // 柱顶数值标签：显示在柱子顶部上方
                        Text(
                            text = if (pair.second >= 60f) "${(pair.second / 60f).toInt()}h${(pair.second % 60f).toInt()}m" else "${pair.second.toInt()}m",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = barColor,
                            maxLines = 1,
                            modifier = Modifier.offset(y = -( (120 * animatedValues[index].value).dp + 2.dp)) // 定位到柱子顶部上方
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    // X 轴标签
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
 * 折线图组件
 *
 * 绘制阅读趋势折线图，支持以下特性：
 * - 折线动画：从起点逐步绘制到终点（1.2 秒动画）
 * - 区域填充：折线下方有渐变半透明填充
 * - 触摸交互：点击数据点可选中并显示浮动提示框（tooltip）
 * - 参考线：Y 轴有虚线参考线（最大值、中间值、最小值）
 * - 选中效果：被选中的数据点有放大光晕和垂直指示线
 *
 * @param data 数据列表，每项为 (标签, 数值) 的键值对
 * @param modifier 应用于容器的 Modifier
 * @param lineColor 折线颜色，默认主题主色
 * @param fillColor 折线下方的渐变填充色列表
 */
@Composable
fun LineChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
    fillColor: List<Color> = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.colorScheme.primary.copy(alpha = 0.05f))
) {
    // 折线绘制进度动画（逐步显示折线）
    val animatedProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(1200),
        label = "lineChartProgress"
    )

    // 计算数据范围：最大值、最小值、极差
    val values = data.map { it.second }
    val maxValue = values.maxOrNull() ?: 1f
    val minValue = values.minOrNull() ?: 0f
    val range = maxValue - minValue
    val surfaceColor = MaterialTheme.colorScheme.surface

    // 当前选中的数据点索引（null 表示未选中）
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    // 图表区域的实际尺寸
    var chartWidth by remember { mutableStateOf(0f) }
    var chartHeight by remember { mutableStateOf(0f) }

    // 根据数据值和图表尺寸计算每个数据点的坐标位置
    val points = remember(values, chartWidth, chartHeight, minValue, range) {
        if (chartWidth <= 0f || chartHeight <= 0f || values.size < 2) emptyList()
        else {
            val stepX = chartWidth / (values.size - 1) // X轴步长
            val effectiveRange = if (range <= 0f) 1f else range
            values.mapIndexed { index, value ->
                val x = index * stepX
                // Y坐标：值越高越靠上，留 20% 的上下边距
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
                    // 点击检测：找到最近的数据点
                    detectTapGestures { tapOffset ->
                        if (points.isEmpty()) return@detectTapGestures
                        // 通过比较距离找到最近的数据点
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
                        // 只选中距离在 60px 以内的点（点击重复选中则取消）
                        selectedIndex = if (dist < 60f) {
                            if (selectedIndex == nearest) null else nearest
                        } else {
                            null
                        }
                    }
                }
        ) {
            // Canvas 绘制区域：左侧留 40dp 给 Y 轴标签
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

                // 绘制 Y 轴参考线（最大值、中间值、最小值）
                val refValues = listOf(maxValue, (maxValue + minValue) / 2f, minValue)
                refValues.forEach { refVal ->
                    val y = drawHeight - ((refVal - minValue) / effectiveRange) * drawHeight * 0.8f - drawHeight * 0.1f
                    // 虚线样式参考线
                    drawLine(
                        color = lineColor.copy(alpha = 0.1f),
                        start = Offset(0f, y),
                        end = Offset(drawWidth, y),
                        strokeWidth = 1f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                    )
                }

                // 计算 Canvas 坐标系中的数据点
                val canvasPoints = values.mapIndexed { index, value ->
                    val x = index * (drawWidth / (values.size - 1))
                    val y = drawHeight - ((value - minValue) / effectiveRange) * drawHeight * 0.8f - drawHeight * 0.1f
                    Offset(x, y)
                }

                // 根据动画进度取可视部分的数据点
                val visibleCount = (canvasPoints.size * animatedProgress).toInt()
                val visiblePoints = canvasPoints.take(visibleCount)

                if (visiblePoints.size >= 2) {
                    // 构建折线路径
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(visiblePoints[0].x, visiblePoints[0].y)
                        for (i in 1 until visiblePoints.size) {
                            lineTo(visiblePoints[i].x, visiblePoints[i].y)
                        }
                    }

                    // 构建填充区域路径（折线 + 底部 + 封闭）
                    val fillPath = androidx.compose.ui.graphics.Path().apply {
                        moveTo(visiblePoints[0].x, drawHeight)
                        visiblePoints.forEach { point ->
                            lineTo(point.x, point.y)
                        }
                        lineTo(visiblePoints.last().x, drawHeight)
                        close()
                    }

                    // 绘制填充区域（渐变半透明）
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(fillColor)
                    )

                    // 绘制折线主线
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )

                    // 绘制数据点
                    visiblePoints.forEachIndexed { idx, point ->
                        val isSelected = idx == selectedIndex
                        if (isSelected) {
                            // 选中时：绘制放大光晕和垂直虚线指示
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
                        // 数据点底色（与背景色一致，制造环形效果）
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isSelected) 8f else 5f,
                            center = point
                        )
                        // 数据点实心
                        drawCircle(
                            color = lineColor,
                            radius = if (isSelected) 5f else 3f,
                            center = point
                        )
                    }
                }
            }

            // Y 轴数值标签（左侧固定区域）
            Column(
                modifier = Modifier.fillMaxHeight().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${maxValue.toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Text("${((maxValue + minValue) / 2).toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
                Text("${minValue.toInt()}", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
            }

            // 浮动提示框 (Tooltip)：点击数据点后显示
            selectedIndex?.let { idx ->
                if (idx < points.size && points.isNotEmpty()) {
                    val point = points[idx]
                    val (label, value) = data[idx]
                    val tooltipText = "$label  ${value.toInt()}分钟"

                    // 计算提示框位置：数据点右上方，不超出顶部边界
                    val xPx = (point.x + 40).toInt() // 补偿左侧 padding
                    val yPx = (point.y - 48f + 8f).coerceAtLeast(4f).toInt()

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(xPx, yPx) }
                            .wrapContentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(lineColor) // 使用折线颜色作为背景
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

        // X 轴标签行
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 40.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 根据数据量动态调整标签密度：最多显示约 6 个标签
            val labelStep = if (data.size <= 7) 1 else data.size / 6
            data.forEachIndexed { index, (label, _) ->
                if (index % labelStep == 0 || index == data.size - 1) {
                    Text(
                        text = label.takeLast(5), // 取最后 5 个字符（如 "05-29"）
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
 * 统计卡片组件
 *
 * 展示单个统计数据指标的迷你卡片。
 * 包含图标、趋势指示（可选）、数值、标题四个部分。
 * 使用 ModernCard 作为容器，保持统一样式。
 *
 * @param title 统计指标的标题（如 "阅读时长"）
 * @param value 统计数值（如 "128"）
 * @param icon 图标 Composable
 * @param modifier 应用于卡片的 Modifier
 * @param trend 趋势文字（如 "+12%"），可选
 * @param trendUp 趋势方向：true=上升（绿色），false=下降（主色）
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
            // 顶部行：图标 + 趋势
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
            // 数值（大字体突出显示）
            Text(
                text = value,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // 标题
            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 饼图组件（环形饼图）
 *
 * 展示阅读类别的分布占比。左侧为 Canvas 绘制的饼图，
 * 右侧为图例列表（彩色方块 + 类别名称 + 百分比）。
 *
 * 支持最多 10 种颜色循环使用。无数据时显示"暂无数据"提示。
 *
 * @param data 数据列表，每项为 (类别名称, 数值) 的键值对
 * @param modifier 应用于容器的 Modifier
 * @param size 饼图直径（dp），默认 180
 */
@Composable
fun PieChart(
    data: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    size: Float = 180f
) {
    // 计算总数
    val total = data.sumOf { it.second.toDouble() }.toFloat()
    // 无数据时显示空状态提示
    if (total <= 0f) {
        Box(modifier = modifier.size(size.dp), contentAlignment = Alignment.Center) {
            Text("暂无数据", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    // 预定义的颜色循环列表（10 种颜色）
    val colors = listOf(
        Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
        Color(0xFFE91E63), Color(0xFF9C27B0), Color(0xFF00BCD4),
        Color(0xFFFF5722), Color(0xFF607D8B), Color(0xFF795548),
        Color(0xFFCDDC39)
    )

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        // 左侧：饼图 Canvas
        Box(Modifier.size(size.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                var sweep = -90f // 从 12 点钟方向开始
                data.forEachIndexed { index, (_, value) ->
                    val angle = (value / total) * 360f // 每项的弧角度
                    drawArc(
                        color = colors[index % colors.size], // 循环使用颜色
                        startAngle = sweep,
                        sweepAngle = angle,
                        useCenter = true, // 实心扇形（非环形）
                        size = this.size,
                        style = Fill
                    )
                    sweep += angle // 累积起始角度
                }
            }
        }

        // 右侧：图例列表
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            data.forEachIndexed { index, (label, value) ->
                val pct = ((value / total) * 100).toInt()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // 彩色方块
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors[index % colors.size])
                    )
                    // 图例标签 + 数值 + 百分比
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
 * GitHub 风格阅读热力图组件
 *
 * 以 7 行（周一到周日）x N 列的网格形式展示每日阅读活跃度。
 * 每个单元格的颜色深度反映了当天的阅读分钟数：
 * 越深 = 阅读时间越长。顶部有月份标签，底部有"少/多"图例。
 *
 * 设计灵感来自 GitHub 的贡献热力图，适用于查看阅读习惯的长期变化。
 *
 * @param dailyMinutes 每日阅读数据，每项为 (日期字符串, 阅读分钟数) 的键值对
 * @param modifier 应用于容器的 Modifier
 * @param accentColor 热力图的强调色，默认主题主色
 */
@Composable
fun ReadingHeatmap(
    dailyMinutes: List<Pair<String, Float>>,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") // 星期标签
    val maxMinutes = dailyMinutes.maxOfOrNull { it.second } ?: 1f // 最高分钟数
    val hasData = dailyMinutes.any { it.second > 0f } // 是否有数据
    val scrollState = rememberScrollState() // 水平滚动状态
    val weeks = remember(dailyMinutes) { dailyMinutes.chunked(7) } // 按周分组

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!hasData) {
            // 无数据时的空状态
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
            // 水平可滚动区域（支持查看多周数据）
            Column(Modifier.fillMaxWidth().horizontalScroll(scrollState).padding(start = 4.dp, end = 4.dp)) {
                // 顶部月份标签行
                val months = remember(dailyMinutes) {
                    dailyMinutes.map { it.first.take(7) } // 提取 "YYYY-MM" 格式
                        .distinct()                          // 去重
                        .map { it.takeLast(2).trimStart('0') + "月" } // 转为 "X月" 格式
                }
                val gridWidth = ((16.dp + 3.dp) * weeks.size) - 3.dp // 整个网格的总宽度
                Row(Modifier.padding(start = 52.dp + 3.dp).width(gridWidth),
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    months.forEach { month ->
                        Text(month, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, softWrap = false)
                    }
                }
                Spacer(Modifier.height(4.dp))
                // 网格主体 + 日期标签
                Row {
                    // 左侧星期标签列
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
                    // 周列（每列 7 个单元格）
                    weeks.forEachIndexed { idx, week ->
                        // 在月份交界处增加间距
                        if (idx > 0) {
                            val thisMonth = week.firstOrNull()?.first?.take(7) ?: ""
                            val prevMonth = weeks[idx - 1].firstOrNull()?.first?.take(7) ?: ""
                            if (thisMonth != prevMonth) {
                                Spacer(Modifier.width(8.dp)) // 月份之间较大间距
                            } else {
                                Spacer(Modifier.width(3.dp)) // 同月内较小间距
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            week.forEach { (_, minutes) ->
                                // 根据阅读分钟数计算颜色强度
                                val intensity = if (maxMinutes > 0f) (minutes / maxMinutes).coerceIn(0f, 1f) else 0f
                                val color = when {
                                    minutes <= 0f -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f) // 无阅读：灰色
                                    intensity < 0.25f -> accentColor.copy(alpha = 0.25f)
                                    intensity < 0.50f -> accentColor.copy(alpha = 0.50f)
                                    intensity < 0.75f -> accentColor.copy(alpha = 0.75f)
                                    else -> accentColor
                                }
                                Box(
                                    Modifier
                                        .size(16.dp) // 单元格大小
                                        .clip(RoundedCornerShape(3.dp)) // 微圆角
                                        .background(color)
                                )
                            }
                            // 不足 7 天时补齐空格
                            repeat(7 - week.size) {
                                Spacer(Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // 底部图例：少 → 多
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
 * 成就分享卡片组件
 *
 * 一张适合截图分享的成就展示卡片，包含：
 * - 圆形图标（根据类别显示不同 emoji）
 * - 成就名称（渐变文字）
 * - 成就描述
 * - 达成日期
 * - 分隔线
 * - 统计信息行（已读本数 + 阅读时长）
 * - 底部品牌标识 "来自 Bookmate · 以书会友"
 *
 * 使用 primaryContainer 作为背景色，便于与其他界面区分。
 *
 * @param achievementName 成就名称
 * @param achievementDesc 成就描述
 * @param categoryIcon 成就类别（"入门"/"阅读"/"互动"/"社交"/"毅力"/"探索"）
 * @param unlockedDate 达成日期字符串
 * @param totalBooks 已读书籍总数
 * @param totalMinutes 总阅读分钟数
 * @param modifier 应用于卡片的 Modifier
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
    // 将分钟数转换为 "XhYm" 格式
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
            // 成就图标：圆形容器内的 emoji
            Box(
                Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(999.dp)) // 圆形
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

            // 成就名称（使用渐变文字组件）
            GradientText(
                text = achievementName,
                fontSize = 24.sp,
                gradientColors = listOf(MaterialTheme.colorScheme.primary),
                fontWeight = FontWeight.Bold
            )

            // 成就描述
            Text(
                achievementDesc,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            )

            // 达成日期
            Text(
                "达成于 $unlockedDate",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )

            // 分隔线
            HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

            // 统计行：已读本数 + 阅读时长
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

            // 底部品牌标识
            Text(
                "来自 Bookmate · 以书会友",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}
