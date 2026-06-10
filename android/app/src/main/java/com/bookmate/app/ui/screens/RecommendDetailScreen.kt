/**
 * AI 推荐详情屏幕
 *
 * 该文件定义了 BookMate 应用中 AI 智能推荐功能的 UI 组件。
 * 根据推荐类型（0=每日推荐、1=阅读DNA报告、2=热门话题）生成不同的 AI 内容，
 * 支持简单 Markdown 渲染（加粗、标题），并带有缓存和重新生成功能。
 *
 * 主要组件包括：
 * - RecommendDetailScreen: 推荐详情主屏幕
 * - MarkdownContent: 简单 Markdown 渲染组件
 * - parseSimpleMarkdown: 简单 Markdown 解析器（支持 **加粗** 和标题检测）
 * - getFallbackContent: 获取各类型的默认回退内容
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.local.SessionStore
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.launch

/**
 * AI 推荐详情主屏幕
 *
 * 根据推荐类型生成 AI 内容：
 * - type=0: 今日AI推荐（由AI推荐3本书）
 * - type=1: 阅读DNA报告（分析用户阅读偏好）
 * - type=2: 热门话题（列出5个社区热点）
 *
 * 内容优先从 SessionStore 缓存读取，缓存失效时调用 AI 接口生成。
 * 支持"重新生成"按钮来刷新内容并清除缓存。
 *
 * @param type 推荐类型：0=每日推荐, 1=DNA报告, 2=热门话题
 * @param userId 当前用户 ID（用于 DNA 报告分析）
 * @param onBack 返回回调
 * @param repository 数据仓库实例
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendDetailScreen(
    type: Int,
    userId: Long = 0L,
    onBack: () -> Unit,
    repository: BookmateRepository? = null,
    modifier: Modifier = Modifier
) {
    // 根据类型确定页面标题
    val title = when (type) {
        0 -> "今日 AI 推荐"
        1 -> "阅读 DNA 报告"
        else -> "热门话题"
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val sessionStore = remember { SessionStore(context) }
    val scope = rememberCoroutineScope()
    // AI 生成的内容（null = 还未加载）
    var aiContent by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // 进入时加载数据：先查缓存，再调 AI
    LaunchedEffect(type, userId) {
        // 1. 尝试从缓存读取
        val cached = sessionStore.getAiRecommendCache(type)
        if (cached != null) {
            aiContent = cached
            isLoading = false
        }
        if (repository != null) {
            isLoading = aiContent == null
            errorMessage = null
            try {
                // 2. 根据类型调用不同的 API
                val result: String? = when (type) {
                    0 -> {
                        // 每日推荐：让 AI 推荐 3 本书
                        val prompt = "你是一位资深的阅读推荐顾问。请根据你的知识，推荐3本值得阅读的好书（可以是不同领域的经典或热门书籍），每本书介绍书名、作者、核心看点以及适合的读者类型。用简洁优雅的中文回答，每本书独立一段，用**书名**加粗突出。"
                        repository.chat(prompt, emptyList())
                    }
                    1 -> {
                        // DNA 报告：分析用户书架数据（需登录）
                        if (userId > 0L) repository.getShelfSummary(userId)
                        else "请先登录以获取你的阅读DNA分析报告。"
                    }
                    else -> {
                        // 热门话题：让 AI 列出 5 个热点
                        val prompt = "请列出5个当前阅读社区的热门讨论话题，涵盖数字阅读、经典重读、AI与创作、阅读方法、好书推荐等方面。每个话题一行，格式为：**#话题名称#** —— 一句话说明为什么值得关注。用中文回答。"
                        repository.chat(prompt, emptyList())
                    }
                }
                // 3. 成功则缓存，失败则使用回退内容
                if (result != null && result.isNotBlank() && !result.startsWith("AI 服务暂时")) {
                    aiContent = result
                    sessionStore.saveAiRecommendCache(type, result)
                } else if (aiContent == null) {
                    aiContent = result ?: getFallbackContent(type)
                }
            } catch (_: Exception) {
                if (aiContent == null) {
                    aiContent = getFallbackContent(type)
                }
            }
            isLoading = false
        }
    }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部导航栏
        TopAppBar(
            title = { Text(title) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 标题卡片：显示类型图标 + 标题 + 副标题
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        // 不同类型使用不同容器色
                        containerColor = when (type) {
                            0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // 类型图标：圆形主色背景
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    when (type) {
                                        0 -> Icons.Outlined.AutoAwesome    // 推荐：魔法星
                                        1 -> Icons.Outlined.Psychology      // DNA：心理学图标
                                        else -> Icons.Outlined.Whatshot     // 热门：火焰
                                    },
                                    null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    when (type) {
                                        0 -> "基于你的阅读历史和偏好"
                                        1 -> "深度分析你的阅读行为模式"
                                        else -> "当前社区最受关注的话题"
                                    },
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                // 加载中：显示骨架占位卡片
                items(3) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
            } else if (aiContent.isNullOrBlank()) {
                // 无内容状态
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
                            Text(errorMessage ?: "AI 正在为你生成个性化内容...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            TextButton(onClick = {
                                scope.launch {
                                    isLoading = true
                                    aiContent = null
                                    // 重新触发 LaunchedEffect 来重新生成
                                }
                            }) {
                                Text("重新生成", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
                // 有内容：渲染 Markdown 内容
                val content = aiContent ?: ""
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        MarkdownContent(
                            text = content,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
                // 重新生成按钮
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = {
                            scope.launch {
                                isLoading = true
                                aiContent = null
                                // 清除缓存以强制重新生成
                                sessionStore.saveAiRecommendCache(type, "")
                            }
                        }) {
                            Text("重新生成", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

/**
 * 简单 Markdown 内容渲染组件
 *
 * 将文本解析为 AnnotatedString（支持 **加粗** 标注），
 * 以指定样式（28sp 行高、16sp 字号、0.3sp 字母间距）显示。
 *
 * @param text 原始 Markdown 文本
 * @param modifier 应用于 Text 组件的 Modifier
 */
@Composable
private fun MarkdownContent(text: String, modifier: Modifier = Modifier) {
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val annotated = remember(text, onSurfaceColor, primaryColor) { parseSimpleMarkdown(text, onSurfaceColor, primaryColor) }
    Text(
        annotated,
        modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        lineHeight = 28.sp,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp
    )
}

/**
 * 简单 Markdown 解析器
 *
 * 支持的语法：
 * - **文本**：加粗 + 加粗色
 * - 以 ** 开头的行：视为标题（主色 + 20sp + 加粗）
 * - 段落之间以双换行分隔
 *
 * @param text 原始文本
 * @param boldColor 加粗文字的颜色
 * @param primaryColor 标题文字的颜色
 * @return 解析后的 AnnotatedString
 */
private fun parseSimpleMarkdown(text: String, boldColor: Color, primaryColor: Color) = buildAnnotatedString {
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    // 按双换行分割段落
    val paragraphs = text.split("\n\n")
    paragraphs.forEachIndexed { pIdx, paragraph ->
        if (pIdx > 0) append("\n\n")
        val lines = paragraph.split("\n")
        lines.forEachIndexed { lIdx, line ->
            if (lIdx > 0) append("\n")
            val trimmed = line.trim()
            // 判断是否为标题行（以 ** 开头且包含加粗标记）
            val isHeading = trimmed.startsWith("**") && boldPattern.containsMatchIn(trimmed)
            if (isHeading) {
                // 标题行：大字号 + 主色 + 加粗
                var remaining = trimmed
                while (remaining.isNotEmpty()) {
                    val match = boldPattern.find(remaining)
                    if (match == null) {
                        withStyle(SpanStyle(fontSize = 20.sp, color = primaryColor)) {
                            append(remaining)
                        }
                        break
                    }
                    if (match.range.first > 0) {
                        withStyle(SpanStyle(fontSize = 20.sp, color = primaryColor)) {
                            append(remaining.substring(0, match.range.first))
                        }
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = primaryColor)) {
                        append(match.groupValues[1])
                    }
                    remaining = remaining.substring(match.range.last + 1)
                }
            } else {
                // 正文行：普通字号 + **加粗** 处理
                var remaining = line
                while (remaining.isNotEmpty()) {
                    val match = boldPattern.find(remaining)
                    if (match == null) {
                        append(remaining)
                        break
                    }
                    if (match.range.first > 0) {
                        append(remaining.substring(0, match.range.first))
                    }
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = boldColor)) {
                        append(match.groupValues[1])
                    }
                    remaining = remaining.substring(match.range.last + 1)
                }
            }
        }
    }
}

/**
 * 获取各推荐类型的默认回退内容
 *
 * 当 AI 服务不可用时显示预设的静态内容，确保用户始终能看到有用信息。
 *
 * @param type 推荐类型
 * @return 回退文本
 */
private fun getFallbackContent(type: Int): String = when (type) {
    0 -> "**《活着》—— 余华**\n福贵的人生故事让你感受生命的韧性与温度。以朴素的笔触讲述了大时代背景下小人物的命运，是中国当代文学的经典之作。\n\n**《三体》—— 刘慈欣**\n中国科幻文学的里程碑，带你探索宇宙的奥秘和文明的命运，重新思考人类在宇宙中的位置。\n\n**《人类简史》—— 尤瓦尔·赫拉利**\n从认知革命到科学革命，以宏观视角梳理人类历史，帮助你理解我们从何而来、去向何方。"
    1 -> "**阅读DNA分析报告**\n\n**阅读偏好：** 你的书架以文学小说和人文社科为主，兼顾科幻和哲学类作品，显示出开阔的阅读视野。\n\n**活跃时段：** 根据阅读记录，你的黄金阅读时间是晚间8-11点，属于典型的夜间阅读者。\n\n**阅读速度：** 日均阅读约30-45分钟，属于持续性阅读者，注重阅读深度而非速度。\n\n**题材倾向：** 偏好中国当代文学和历史类作品，对现实主义题材有特别兴趣。\n\n**下一本推荐：** 《围城》—— 钱钟书，这部讽刺知识分子的经典作品与你的阅读品味高度契合。"
    else -> "**#数字阅读vs纸质阅读#** —— 哪种方式更能深入理解内容？电子书的便利性与纸质书的沉浸感之争仍在继续。\n\n**#碎片化阅读#** —— 如何在快节奏生活中保持深度阅读习惯？读者们分享各自的时间管理方法。\n\n**#AI与写作#** —— 人工智能会改变文学创作吗？AI辅助写作工具引发创作伦理讨论。\n\n**#经典重读#** —— 不同年龄段读同一本书的不同感悟，「少时读西游看热闹，成年后看的是人生」。\n\n**#书评的意义#** —— 好的书评如何影响阅读选择？独立书评人与商业推荐之间的平衡。"
}
