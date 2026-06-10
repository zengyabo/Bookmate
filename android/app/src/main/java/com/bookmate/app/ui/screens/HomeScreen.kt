/**
 * HomeScreen.kt — BookMate 首页（发现页）
 *
 * 本文件是 BookMate 社交阅读应用的主页面 UI 实现。
 * 首页是用户打开 App 后看到的第一个界面，承担"发现与推荐"的核心职责。
 *
 * 页面结构（从上到下）：
 * 1. 顶部品牌标识栏（含搜索和通知入口）
 * 2. 横向滚动分类标签（全部、小说、文学等）
 * 3. Hero 卡片区（AI 推荐、阅读 DNA 报告、热门话题、书籍对决）
 * 4. 书友共读榜（横向滚动展示热门书籍）
 * 5. 为你推荐（个性化推荐书籍列表）
 *
 * 设计理念：
 * - 采用"瀑布流卡片"布局，信息密度适中
 * - 使用交错动画（Staggered Entrance）让三个区块依次出现，增强视觉节奏
 * - 支持下拉刷新（Pull-to-Refresh）
 * - 加载中显示骨架屏（Skeleton），避免白屏闪烁
 */

package com.bookmate.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.data.model.BookDto
import com.bookmate.app.ui.components.*
import com.bookmate.app.ui.components.CardElevation
import com.bookmate.app.ui.theme.AppGradients

/**
 * 首页主体内容组件
 *
 * 负责渲染 BookMate 首页的全部内容，包括分类筛选、Hero 卡片、
 * 共读榜单和个性化推荐等核心区块。通过交错入场动画使页面更生动。
 *
 * @param books            当前展示的书籍列表（已按分类和推荐算法筛选）
 * @param loading          是否正在首次加载（true 时显示骨架屏代替真实内容）
 * @param isRefreshing     是否正在下拉刷新中（true 时显示刷新指示器但不替换内容）
 * @param onRefresh        用户触发下拉刷新时的回调
 * @param onBookClick      用户点击某本推荐书籍时的回调，传入被点击的书籍对象
 * @param onViewAll        用户点击"查看全部"时的回调，导航到完整榜单页
 * @param selectedCategory 当前选中的分类标签（如"全部"、"小说"等）
 * @param categories       可用的所有分类标签列表
 * @param onCategoryClick  用户点击某个分类标签时的回调
 * @param onSearchClick    用户点击搜索图标时的回调
 * @param onNotifications  用户点击通知图标时的回调
 * @param onRecommendClick 用户点击 Hero 卡片时的回调，传入卡片索引（0=AI推荐, 1=DNA报告, 2=热门话题）
 * @param onBattleClick    用户点击"书籍对决"卡片时的回调
 * @param onFavoriteClick  用户点击收藏某本书时的回调
 * @param modifier         可选的 Modifier，用于外部调整布局
 */
@Composable
internal fun HomeScreenContent(
    books: List<BookDto>,
    loading: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onBookClick: (BookDto) -> Unit,
    onViewAll: () -> Unit,
    selectedCategory: String = "全部",
    categories: List<String> = listOf("全部", "小说", "文学", "历史", "科幻", "哲学", "经济"),
    onCategoryClick: (String) -> Unit = {},
    onSearchClick: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onRecommendClick: (Int) -> Unit = {},
    onBattleClick: () -> Unit = {},
    onFavoriteClick: (BookDto) -> Unit = {},
    modifier: Modifier = Modifier
) {
    // ── 交错入场动画状态 ──
    // 三个动画状态分别控制 Hero 卡片、共读榜、推荐区块的逐次出现
    // 每次间隔 120ms，产生"波浪式"的视觉入场效果
    var heroVisible by remember { mutableStateOf(false) }
    var shelfVisible by remember { mutableStateOf(false) }
    var recVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        heroVisible = true
        kotlinx.coroutines.delay(120)
        shelfVisible = true
        kotlinx.coroutines.delay(120)
        recVisible = true
    }

    // 首次加载且无数据时展示骨架屏，避免空白页面闪烁
    if (loading && books.isEmpty() && !isRefreshing) {
        SkeletonHomeGrid(modifier = modifier)
        return
    }

    // 下拉刷新包装器：支持用户下拉手势触发数据刷新
    PullToRefreshWrapper(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())  // 整个页面可纵向滚动
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)  // 各区块间距 24dp
        ) {
        // ── 顶部品牌栏：包含搜索按钮和通知按钮 ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TopBrand(showSearch = true, onSearchClick = onSearchClick, onNotifications = onNotifications)
        }

        // ── 横向滚动的分类标签栏 ──
        // 用户可通过点击标签切换书籍分类，选中标签以高亮色显示
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                AssistChip(
                    onClick = { onCategoryClick(category) },
                    label = { Text(category) },
                    colors = AssistChipDefaults.assistChipColors(
                        // 选中标签使用主色容器色，未选中使用表面色
                        containerColor = if (selectedCategory == category) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        labelColor = if (selectedCategory == category) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        // ── Hero 卡片区：展示 4 个特色功能入口 ──
        // 从左到右依次为：AI 推荐 | DNA 报告 | 热门话题 | 书籍对决
        // 使用淡入 + 水平滑动动画入场，方向从左侧滑入（it/4 控制滑动幅度）
        androidx.compose.animation.AnimatedVisibility(
            visible = heroVisible,
            enter = androidx.compose.animation.fadeIn(animationSpec = tween(400)) +
                    androidx.compose.animation.slideInHorizontally(animationSpec = tween(400)) { it / 4 }
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 卡片 0 — AI 推荐：带脉冲动画的精选推荐入口
                HeroAiCard(onClick = { onRecommendClick(0) })

                // 卡片 1 — 阅读 DNA 报告
                // 展示用户的阅读行为分析报告入口，采用次要容器色
                Card(
                    modifier = Modifier.width(260.dp).height(190.dp)
                        .clickable { onRecommendClick(1) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // 图标容器：圆形背景 + 心理学图标
                            Box(modifier = Modifier.size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Psychology, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(22.dp))
                            }
                            Text("阅读 DNA 报告", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("查看你的阅读DNA分析，发现独特的阅读模式", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("查看报告 →", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 卡片 2 — 热门话题
                Card(
                    modifier = Modifier.width(240.dp).height(190.dp)
                        .clickable { onRecommendClick(2) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp))
                            }
                            Text("热门话题", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("看看大家都在讨论哪些热门阅读话题", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("浏览话题 →", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium)
                    }
                }

                // 卡片 3 — 书籍对决（Battle PK）
                // 用户可以投票支持自己喜欢的书籍
                Card(
                    modifier = Modifier.width(240.dp).height(190.dp)
                        .clickable { onBattleClick() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(modifier = Modifier.size(40.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SportsEsports, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                            }
                            Text("书籍对决", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("为你喜欢的书籍投票，看看哪本更受欢迎", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("参与对决 →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // ── 书友共读榜区块标题 ──
        // 标题使用 headlineLarge 字号 + 主色下划线装饰，突出视觉重点
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("书友共读榜", style = MaterialTheme.typography.headlineLarge)
                // 标题下方的装饰性色条
                Box(Modifier.width(32.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
            }
            TextButton(onClick = onViewAll, contentPadding = PaddingValues(0.dp)) {
                Text("查看全部", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }
        }

        // ── 书友共读榜内容 ──
        // 横向滚动列表，最多展示 3 本书；无数据时显示骨架屏占位
        androidx.compose.animation.AnimatedVisibility(
            visible = shelfVisible,
            enter = androidx.compose.animation.fadeIn(tween(400)) +
                    androidx.compose.animation.slideInHorizontally(tween(400)) { it / 4 }
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (books.isEmpty()) {
                    // 无内容时显示 3 个骨架屏占位卡
                    repeat(3) { ShimmerLoading(modifier = Modifier.width(140.dp).height(240.dp)) }
                } else {
                    books.take(3).forEach { book ->
                        Column(Modifier.width(140.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            // 使用 3D 封面组件展示书籍封面
                            BookCover3D(
                                imageUrl = book.coverUrl ?: "",
                                modifier = Modifier.width(140.dp).height(210.dp),
                                title = book.title,
                                showTitle = false
                            )
                            TextButton(onClick = { onBookClick(book) }, contentPadding = PaddingValues(0.dp)) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(book.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface)
                                    Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 为你推荐区块标题 ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("为你推荐", style = MaterialTheme.typography.headlineMedium)
                // 使用次要色装饰线，与"共读榜"形成视觉区分
                Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.secondary))
            }
        }

        // ── 个性化推荐书籍列表 ──
        // 横向滚动卡片列表，每张卡片包含封面、书名和作者
        androidx.compose.animation.AnimatedVisibility(
            visible = recVisible,
            enter = androidx.compose.animation.fadeIn(tween(400)) +
                    androidx.compose.animation.slideInHorizontally(tween(400)) { it / 4 }
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (books.isEmpty()) {
                    // 无内容时展示堆叠封面占位
                    StackedBookCovers(imageUrls = listOf("", "", ""), modifier = Modifier.height(240.dp))
                } else {
                    books.take(5).forEach { book ->
                        Card(
                            modifier = Modifier.width(150.dp).height(250.dp)
                                .shadow(4.dp, RoundedCornerShape(14.dp), clip = false)  // 卡片阴影增加立体感
                                .clickable { onBookClick(book) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // 书籍封面图片（使用 Coil 异步加载）
                                AsyncImage(
                                    model = book.coverUrl,
                                    contentDescription = book.title,
                                    modifier = Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(10.dp))
                                )
                                Text(book.title, maxLines = 1, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                Text(book.author, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
    }
}

// ─────────────────────────────────────────────────────────
// Hero AI 推荐卡片组件
// ─────────────────────────────────────────────────────────

/**
 * Hero AI 推荐卡片
 *
 * 首页 Hero 区的主推卡片，用于展示 AI 驱动的每日书籍推荐。
 * 特色：带有缓慢脉冲呼吸动画的半透明遮罩层，营造"活力和科技感"的视觉氛围。
 * 使用渐变色背景 + 圆形图标 + 渐变按钮的组合，是整个首页最显眼的入口。
 *
 * @param onClick 用户点击卡片或"立即探索"按钮时的回调
 */
@Composable
private fun HeroAiCard(onClick: () -> Unit) {
    // 无限脉冲动画：alpha 值在 0.03～0.08 之间往返，周期 2000ms
    // 产生柔和的呼吸灯效果，吸引用户注意
    val infiniteTransition = rememberInfiniteTransition(label = "heroPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.03f, targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "pulseA"
    )

    Card(
        modifier = Modifier.width(320.dp).height(210.dp).clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),  // 透明底色，由内部 Box 提供渐变
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(
                    // 垂直渐变背景：从主色容器渐变为表面色
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)
                    )
                )
        ) {
            // 脉冲呼吸灯遮罩层：透明度随时间波动
            Box(
                Modifier.fillMaxSize().background(
                    MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                )
            )

            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 标题行：圆形图标 + "今日 AI 推荐"标题
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text("今日 AI 推荐", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    // 副标题描述
                    Text(
                        "AI 根据你的阅读偏好，为你精选今日好书推荐",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
                // 操作按钮：渐变填充 + 箭头图标
                GradientButton(
                    onClick = onClick,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("立即探索", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
