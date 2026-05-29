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
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (battles.isEmpty()) {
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

@Composable
private fun BattleCard(battle: BattleUi, onVote: (Long, String) -> Unit) {
    var votedSide by remember(battle.myVote) { mutableStateOf(battle.myVote) }
    var showResult by remember { mutableStateOf(battle.myVote != null || !battle.active) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                battle.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top
            ) {
                // Book A
                Column(
                    Modifier.weight(1f).clickable(enabled = battle.active && votedSide == null) {
                        
votedSide = "A"
                        showResult = true
                        onVote(battle.id, "A")
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsyncImage(
                        model = battle.bookACoverUrl,
                        contentDescription = battle.bookATitle,
                        modifier = Modifier
                            .width(120.dp).height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(battle.bookATitle, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp, textAlign = TextAlign.Center)
                    Text(battle.bookAAuthor, fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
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

                // VS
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

                // Book B
                Column(
                    Modifier.weight(1f).clickable(enabled = battle.active && votedSide == null) {
                        
votedSide = "B"
                        showResult = true
                        onVote(battle.id, "B")
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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

            // Vote progress bar
            if (showResult && battle.totalVotes > 0) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${battle.percentA}%", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text("${battle.percentB}%", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary)
                    }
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
