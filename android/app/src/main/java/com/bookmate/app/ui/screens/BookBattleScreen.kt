/**
 * 书籍对决屏幕
 *
 * 该文件定义了 BookMate 应用中"书籍对决"功能的所有 UI 组件。
 * 用户可以在两本书之间投票选择自己喜欢的书，查看投票结果。
 * 主要组件包括：
 * - BattleUi: 对决数据的 UI 模型
 * - BookBattleScreen: 对决列表主屏幕
 * - BattleCard: 单个对决卡片
 */
package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.bookmate.app.ui.components.GradientButton
import com.bookmate.app.ui.components.GradientText
import com.bookmate.app.ui.theme.AppGradients

/**
 * 书籍对决的 UI 数据模型
 *
 * @param id 对决的唯一标识符
 * @param title 对决标题（例如"《三体》vs《流浪地球》"）
 * @param votesA 书籍 A 获得的票数
 * @param votesB 书籍 B 获得的票数
 * @param percentA 书籍 A 的得票百分比
 * @param percentB 书籍 B 的得票百分比
 * @param totalVotes 总投票数
 * @param bookATitle 书籍 A 的书名
 * @param bookAAuthor 书籍 A 的作者
 * @param bookACoverUrl 书籍 A 的封面图片 URL
 * @param bookBTitle 书籍 B 的书名
 * @param bookBAuthor 书籍 B 的作者
 * @param bookBCoverUrl 书籍 B 的封面图片 URL
 * @param active 对决是否仍在进行中（false 表示已结束，不可再投票）
 * @param myVote 当前用户已投的选项（"A"、"B" 或 null 表示未投票）
 */
data class BattleUi(
    val id: Long,
    val title: String,
    val votesA: Int,
    val votesB: Int,
    val percentA: Int,
    val percentB: Int,
    val totalVotes: Int,
    val bookATitle: String,
    val bookAAuthor: String,
    val bookACoverUrl: String,
    val bookBTitle: String,
    val bookBAuthor: String,
    val bookBCoverUrl: String,
    val active: Boolean,
    val myVote: String? = null
)

/**
 * 书籍对决主屏幕
 *
 * 展示所有正在进行或已结束的书籍对决列表。每场对决让用户在两本书之间投票。
 * 支持三种状态：加载中、空列表、正常列表。
 *
 * @param battles 对决数据列表，每项包含两本书的信息和投票数据
 * @param loading 是否正在加载数据，为 true 时显示加载指示器
 * @param onBack 点击返回按钮时的回调
 * @param onVote 用户投票时的回调，参数为 (对决ID, 投票选项"A"或"B")
 * @param onRefresh 点击刷新按钮时的回调，默认为空操作
 * @param modifier 应用于根布局的 Modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookBattleScreen(
    battles: List<BattleUi>,
    loading: Boolean,
    onBack: () -> Unit,
    onVote: (Long, String) -> Unit,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部导航栏：标题 + 返回按钮 + 刷新按钮
        TopAppBar(
            title = { Text("书籍对决", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            },
            actions = {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Outlined.Refresh, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        )

        if (loading) {
            // 加载状态：居中显示旋转进度指示器
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (battles.isEmpty()) {
            // 空状态：显示游戏手柄图标和提示文字
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.SportsEsports, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("暂无进行中的对决", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            // 正常状态：可滚动的对决卡片列表
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                battles.forEach { battle ->
                    BattleCard(battle = battle, onVote = onVote)
                }
            }
        }
    }
}

/**
 * 单场对决卡片组件
 *
 * 显示两本书并排对比，中间有 VS 徽章和总票数。
 * 点击任一书籍封面即可投票（仅在对决活跃且用户未投票时可用）。
 * 投票后显示百分比进度条，展示双方的得票比例。
 *
 * 关键交互逻辑：
 * - 投票前：可点击书籍进行投票，不显示进度条
 * - 投票后：显示"已投票"标签和百分比进度条，不可再次投票
 * - 对决已结束：显示"对决已结束"提示，不可投票
 *
 * @param battle 对决数据，包含双方书籍信息、票数和状态
 * @param onVote 投票回调，参数为 (对决ID, 投票选项"A"或"B")
 */
@Composable
private fun BattleCard(battle: BattleUi, onVote: (Long, String) -> Unit) {
    // 跟踪当前用户已投的选项（"A"/"B"/null）
    var votedSide by remember(battle.myVote) { mutableStateOf(battle.myVote) }
    // 是否显示投票结果：已投票或对决已结束时显示
    var showResult by remember { mutableStateOf(battle.myVote != null || !battle.active) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // 对决标题，居中显示
            Text(
                battle.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // 书籍 A、VS 徽章、书籍 B 三栏并排布局
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                // 书籍 A 区域
                Column(
                    Modifier.weight(1f).clickable(enabled = battle.active && votedSide == null) {
                        // 点击投票给 A：仅在对决活跃且用户未投票时响应
                        votedSide = "A"
                        showResult = true
                        onVote(battle.id, "A")
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 书籍 A 封面图片，通过 Coil 异步加载
                    AsyncImage(
                        model = battle.bookACoverUrl,
                        contentDescription = battle.bookATitle,
                        modifier = Modifier
                            .width(120.dp).height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    // 书名，单行超长省略
                    Text(battle.bookATitle, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp, textAlign = TextAlign.Center)
                    // 作者名
                    Text(battle.bookAAuthor, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // 如果已投 A，显示"已投票"标签
                    if (votedSide == "A") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Text("已投票", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // VS 徽章：圆形容器内显示"VS"文字，下方显示总票数
                Column(Modifier.padding(top = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("VS", color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${battle.totalVotes} 票", fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // 书籍 B 区域（结构与书籍 A 完全对称）
                Column(
                    Modifier.weight(1f).clickable(enabled = battle.active && votedSide == null) {
                        // 点击投票给 B
                        votedSide = "B"
                        showResult = true
                        onVote(battle.id, "B")
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 书籍 B 封面图片
                    AsyncImage(
                        model = battle.bookBCoverUrl,
                        contentDescription = battle.bookBTitle,
                        modifier = Modifier
                            .width(120.dp).height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(battle.bookBTitle, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text(battle.bookBAuthor, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // 如果已投 B，显示"已投票"标签
                    if (votedSide == "B") {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        ) {
                            Text("已投票", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 投票进度条：仅在显示结果且有人投票时显示
            if (showResult && battle.totalVotes > 0) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // 百分比标签行：A 的百分比在左，B 在右
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${battle.percentA}%", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text("${battle.percentB}%", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    // 水平进度条：按百分比权重分配 A（主色）和 B（次要色）的宽度
                    // coerceAtLeast(1f) 确保即使百分比为 0 也有最小宽度，防止一方完全消失
                    Box(
                        Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            Box(
                                Modifier
                                    .weight(battle.percentA.toFloat().coerceAtLeast(1f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                Modifier
                                    .weight(battle.percentB.toFloat().coerceAtLeast(1f))
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                        }
                    }
                }
            }

            // 对决已结束提示：不可再投票
            if (!battle.active) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("对决已结束", modifier = Modifier.padding(8.dp).fillMaxWidth(),
                        textAlign = TextAlign.Center, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
