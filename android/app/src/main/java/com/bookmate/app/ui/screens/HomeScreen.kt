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
    // Staggered entrance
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

    if (loading && books.isEmpty() && !isRefreshing) {
        SkeletonHomeGrid(modifier = modifier)
        return
    }

    PullToRefreshWrapper(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TopBrand(showSearch = true, onSearchClick = onSearchClick, onNotifications = onNotifications)
        }

        // Category chips
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            categories.forEach { category ->
                AssistChip(
                    onClick = { onCategoryClick(category) },
                    label = { Text(category) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (selectedCategory == category) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        labelColor = if (selectedCategory == category) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }

        // ── Hero cards: 3 distinct personalities ──
        androidx.compose.animation.AnimatedVisibility(
            visible = heroVisible,
            enter = androidx.compose.animation.fadeIn(animationSpec = tween(400)) +
                    androidx.compose.animation.slideInHorizontally(animationSpec = tween(400)) { it / 4 }
        ) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Card 0 — AI 推荐：焦点时刻
                HeroAiCard(onClick = { onRecommendClick(0) })

                // Card 1 — DNA 报告
                Card(
                    modifier = Modifier.width(260.dp).height(190.dp)
                        .clickable { onRecommendClick(1) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

                // Card 2 — 热门话题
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

                // Card 3 — 书籍PK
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

        // ── 书友共读榜 section ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("书友共读榜", style = MaterialTheme.typography.headlineLarge)
                Box(Modifier.width(32.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
            }
            TextButton(onClick = onViewAll, contentPadding = PaddingValues(0.dp)) {
                Text("查看全部", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = shelfVisible,
            enter = androidx.compose.animation.fadeIn(tween(400)) +
                    androidx.compose.animation.slideInHorizontally(tween(400)) { it / 4 }
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (books.isEmpty()) {
                    repeat(3) { ShimmerLoading(modifier = Modifier.width(140.dp).height(240.dp)) }
                } else {
                    books.take(3).forEach { book ->
                        Column(Modifier.width(140.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

        // ── 为你推荐 section ──
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("为你推荐", style = MaterialTheme.typography.headlineMedium)
                Box(Modifier.width(24.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.secondary))
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = recVisible,
            enter = androidx.compose.animation.fadeIn(tween(400)) +
                    androidx.compose.animation.slideInHorizontally(tween(400)) { it / 4 }
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (books.isEmpty()) {
                    StackedBookCovers(imageUrls = listOf("", "", ""), modifier = Modifier.height(240.dp))
                } else {
                    books.take(5).forEach { book ->
                        Card(
                            modifier = Modifier.width(150.dp).height(250.dp)
                                .shadow(4.dp, RoundedCornerShape(14.dp), clip = false)
                                .clickable { onBookClick(book) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

// ── Hero card composable ──

@Composable
private fun HeroAiCard(onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "heroPulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.03f, targetValue = 0.08f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "pulseA"
    )

    Card(
        modifier = Modifier.width(320.dp).height(210.dp).clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)
                    )
                )
        ) {
            // Pulse accent overlay
            Box(
                Modifier.fillMaxSize().background(
                    MaterialTheme.colorScheme.primary.copy(alpha = pulseAlpha)
                )
            )

            Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Text(
                        "AI 根据你的阅读偏好，为你精选今日好书推荐",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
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




