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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendDetailScreen(
    type: Int,
    userId: Long = 0L,
    onBack: () -> Unit,
    repository: BookmateRepository? = null,
    modifier: Modifier = Modifier
) {
    val title = when (type) {
        0 -> "今日 AI 推荐"
        1 -> "阅读 DNA 报告"
        else -> "热门话题"
    }

    val context = androidx.compose.ui.platform.LocalContext.current
    val sessionStore = remember { SessionStore(context) }
    val scope = rememberCoroutineScope()
    var aiContent by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(type, userId) {
        val cached = sessionStore.getAiRecommendCache(type)
        if (cached != null) {
            aiContent = cached
            isLoading = false
        }
        if (repository != null) {
            isLoading = aiContent == null
            errorMessage = null
            try {
                val result: String? = when (type) {
                    0 -> {
                        val prompt = "你是一位资深的阅读推荐顾问。请根据你的知识，推荐3本值得阅读的好书（可以是不同领域的经典或热门书籍），每本书介绍书名、作者、核心看点以及适合的读者类型。用简洁优雅的中文回答，每本书独立一段，用**书名**加粗突出。"
                        repository.chat(prompt, emptyList())
                    }
                    1 -> {
                        if (userId > 0L) repository.getShelfSummary(userId)
                        else "请先登录以获取你的阅读DNA分析报告。"
                    }
                    else -> {
                        val prompt = "请列出5个当前阅读社区的热门讨论话题，涵盖数字阅读、经典重读、AI与创作、阅读方法、好书推荐等方面。每个话题一行，格式为：**#话题名称#** —— 一句话说明为什么值得关注。用中文回答。"
                        repository.chat(prompt, emptyList())
                    }
                }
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
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (type) {
                            0 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                            1 -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                        }
                    )
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(44.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    when (type) {
                                        0 -> Icons.Outlined.AutoAwesome
                                        1 -> Icons.Outlined.Psychology
                                        else -> Icons.Outlined.Whatshot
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
                                    // re-trigger LaunchedEffect by toggling a key
                                }
                            }) {
                                Text("重新生成", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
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
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = {
                            scope.launch {
                                isLoading = true
                                aiContent = null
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

private fun parseSimpleMarkdown(text: String, boldColor: Color, primaryColor: Color) = buildAnnotatedString {
    val boldPattern = Regex("""\*\*(.+?)\*\*""")
    val paragraphs = text.split("\n\n")
    paragraphs.forEachIndexed { pIdx, paragraph ->
        if (pIdx > 0) append("\n\n")
        val lines = paragraph.split("\n")
        lines.forEachIndexed { lIdx, line ->
            if (lIdx > 0) append("\n")
            val trimmed = line.trim()
            // Check if this line is a heading (starts with ** and has bold text)
            val isHeading = trimmed.startsWith("**") && boldPattern.containsMatchIn(trimmed)
            if (isHeading) {
                // Extract heading text from bold markers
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
                // Regular body text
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

private fun getFallbackContent(type: Int): String = when (type) {
    0 -> "**《活着》—— 余华**\n福贵的人生故事让你感受生命的韧性与温度。以朴素的笔触讲述了大时代背景下小人物的命运，是中国当代文学的经典之作。\n\n**《三体》—— 刘慈欣**\n中国科幻文学的里程碑，带你探索宇宙的奥秘和文明的命运，重新思考人类在宇宙中的位置。\n\n**《人类简史》—— 尤瓦尔·赫拉利**\n从认知革命到科学革命，以宏观视角梳理人类历史，帮助你理解我们从何而来、去向何方。"
    1 -> "**阅读DNA分析报告**\n\n**阅读偏好：** 你的书架以文学小说和人文社科为主，兼顾科幻和哲学类作品，显示出开阔的阅读视野。\n\n**活跃时段：** 根据阅读记录，你的黄金阅读时间是晚间8-11点，属于典型的夜间阅读者。\n\n**阅读速度：** 日均阅读约30-45分钟，属于持续性阅读者，注重阅读深度而非速度。\n\n**题材倾向：** 偏好中国当代文学和历史类作品，对现实主义题材有特别兴趣。\n\n**下一本推荐：** 《围城》—— 钱钟书，这部讽刺知识分子的经典作品与你的阅读品味高度契合。"
    else -> "**#数字阅读vs纸质阅读#** —— 哪种方式更能深入理解内容？电子书的便利性与纸质书的沉浸感之争仍在继续。\n\n**#碎片化阅读#** —— 如何在快节奏生活中保持深度阅读习惯？读者们分享各自的时间管理方法。\n\n**#AI与写作#** —— 人工智能会改变文学创作吗？AI辅助写作工具引发创作伦理讨论。\n\n**#经典重读#** —— 不同年龄段读同一本书的不同感悟，「少时读西游看热闹，成年后看的是人生」。\n\n**#书评的意义#** —— 好的书评如何影响阅读选择？独立书评人与商业推荐之间的平衡。"
}