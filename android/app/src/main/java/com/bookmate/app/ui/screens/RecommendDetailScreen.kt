package com.bookmate.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.local.SessionStore
import com.bookmate.app.data.repo.BookmateRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecommendDetailScreen(
    type: Int,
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

    LaunchedEffect(type) {
        // Check cache first
        val cached = sessionStore.getAiRecommendCache(type)
        if (cached != null) {
            aiContent = cached
            isLoading = false
        }
        if (repository != null) {
            isLoading = aiContent == null
            val prompt = when (type) {
                0 -> "请根据当前热门书单，推荐3本适合阅读的书，每本用一段话说明推荐理由。用中文回答。"
                1 -> "请分析一个虚构读者的阅读DNA：阅读偏好、活跃时段、阅读速度、题材倾向，并给出下一本推荐。用中文回答，分点列出。"
                else -> "请列出5个当前热门阅读话题，每个话题用一句话说明为什么值得关注。用中文回答。"
            }
            val result = repository.chat(prompt, emptyList())
            if (result != null && result.isNotBlank() && !result.startsWith("AI 服务暂时")) {
                aiContent = result
                sessionStore.saveAiRecommendCache(type, result)
            } else if (aiContent == null) {
                aiContent = when (type) {
                    0 -> "**今日AI推荐**\n\n1. **《活着》—— 余华**\n福贵的人生故事让你感受生命的韧性与温度。这本书以朴素的笔触讲述了大时代背景下小人物的命运，是中国当代文学的经典之作。\n\n2. **《三体》—— 刘慈欣**\n中国科幻文学的里程碑，带你探索宇宙的奥秘和文明的命运。黑暗森林法则和降维打击等概念引人深思。\n\n3. **《人类简史》—— 尤瓦尔·赫拉利**\n从认知革命到科学革命，以宏观视角梳理人类历史，帮助你理解我们从何而来、去向何方。"
                    1 -> "**阅读DNA分析报告**\n\n**阅读偏好：** 你的书架以文学小说和人文社科为主，兼顾科幻和哲学类作品，显示出开阔的阅读视野。\n\n**活跃时段：** 根据阅读记录，你的黄金阅读时间是晚间8-11点，属于典型的夜间阅读者。\n\n**阅读速度：** 日均阅读约30-45分钟，属于持续性阅读者，注重阅读深度而非速度。\n\n**题材倾向：** 偏好中国当代文学和历史类作品，对现实主义题材有特别兴趣。\n\n**下一本推荐：** 《围城》—— 钱钟书，这部讽刺知识分子的经典作品与你的阅读品味高度契合。"
                    else -> "**热门阅读话题**\n\n1. **#数字阅读vs纸质阅读#** —— 哪种方式更能深入理解内容？电子书的便利性与纸质书的沉浸感之争仍在继续。\n\n2. **#碎片化阅读#** —— 如何在快节奏生活中保持深度阅读习惯？读者们分享各自的时间管理方法。\n\n3. **#AI与写作#** —— 人工智能会改变文学创作吗？AI辅助写作工具引发创作伦理讨论。\n\n4. **#经典重读#** —— 不同年龄段读同一本书的不同感悟，「少时读西游看热闹，成年后看的是人生」。\n\n5. **#书评的意义#** —— 好的书评如何影响阅读选择？独立书评人与商业推荐之间的平衡。"
                }
            }
            isLoading = false
        }
    }

    // Parse AI content into structured sections
    data class ContentSection(val title: String?, val body: String, val isNumbered: Boolean, val icon: androidx.compose.ui.graphics.vector.ImageVector?)

    val contentSections = remember(aiContent) {
        val text = aiContent
        if (text.isNullOrBlank()) emptyList()
        else {
            text.split("\n\n").filter { it.isNotBlank() }.mapNotNull { block ->
                val trimmed = block.trim()
                val lines = trimmed.lines()
                if (lines.isEmpty()) return@mapNotNull null

                val firstLine = lines.first().trim()
                // Detect numbered headers: "1.", "2.", "1、", etc.
                val numberedMatch = Regex("""^(\d+)[\.、\)]\s*(.*)""").find(firstLine)

                if (numberedMatch != null) {
                    val num = numberedMatch.groupValues[1]
                    val rest = numberedMatch.groupValues[2].ifBlank {
                        lines.drop(1).joinToString(" ")
                    }
                    ContentSection(
                        title = "推荐 $num",
                        body = if (rest.isNotBlank()) rest else trimmed.removePrefix(firstLine).trim(),
                        isNumbered = true,
                        icon = null
                    )
                } else {
                    // Check if first line is bold (wrapped in **)
                    val boldMatch = Regex("""^\*\*(.+?)\*\*""").find(firstLine)
                    if (boldMatch != null) {
                        val titleText = boldMatch.groupValues[1]
                        val bodyText = if (lines.size > 1) lines.drop(1).joinToString("\n").trim()
                                      else trimmed.removePrefix("**$titleText**").trim().removePrefix("**").trim()
                        ContentSection(
                            title = titleText,
                            body = bodyText.ifBlank { trimmed },
                            isNumbered = false,
                            icon = null
                        )
                    } else if (firstLine.startsWith("#")) {
                        val titleText = firstLine.removePrefix("#").trim().removePrefix("#").trim().removePrefix("#").trim()
                        ContentSection(
                            title = titleText,
                            body = lines.drop(1).joinToString("\n").trim().ifBlank { trimmed },
                            isNumbered = false,
                            icon = null
                        )
                    } else {
                        // Regular paragraph - use first sentence as implicit title if long enough
                        val sentences = trimmed.split(Regex("""[。！？]"""), limit = 2)
                        if (sentences.size >= 2 && sentences[0].length in 4..30) {
                            ContentSection(
                                title = sentences[0].trim(),
                                body = sentences.drop(1).joinToString("。").trim().removePrefix("。").trim(),
                                isNumbered = false,
                                icon = null
                            )
                        } else {
                            ContentSection(title = null, body = trimmed, isNumbered = false, icon = null)
                        }
                    }
                }
            }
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
            // Hero header card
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
            } else if (contentSections.isEmpty()) {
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
                            Text("AI 正在为你生成个性化内容...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                            TextButton(onClick = {
                                scope.launch {
                                    isLoading = true
                                    aiContent = null
                                    val prompt = when (type) {
                                        0 -> "请根据当前热门书单，推荐3本适合阅读的书，每本用一段话说明推荐理由。用中文回答。"
                                        1 -> "请分析一个虚构读者的阅读DNA：阅读偏好、活跃时段、阅读速度、题材倾向，并给出下一本推荐。用中文回答，分点列出。"
                                        else -> "请列出5个当前热门阅读话题，每个话题用一句话说明为什么值得关注。用中文回答。"
                                    }
                                    val result = repository?.chat(prompt, emptyList())
                                    aiContent = result
                                    if (result != null && result.isNotBlank() && !result.startsWith("AI 服务暂时")) {
                                        sessionStore.saveAiRecommendCache(type, result)
                                    }
                                    isLoading = false
                                }
                            }) {
                                Text("重新生成", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            } else {
                items(contentSections.size) { idx ->
                    val section = contentSections[idx]
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = if (section.isNumbered)
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        else null
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (section.title != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (section.isNumbered) {
                                        Box(
                                            Modifier.size(28.dp).clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                "${idx + 1}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        section.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Text(
                                section.body,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 24.sp
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}