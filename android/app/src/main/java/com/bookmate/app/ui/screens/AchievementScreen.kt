package com.bookmate.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookmate.app.data.model.AchievementDto
import com.bookmate.app.ui.components.AchievementShareCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementScreen(
    achievements: List<AchievementDto>,
    onBack: () -> Unit,
    totalBooks: Int = 0,
    totalMinutes: Long = 0
) {
    var shareAchievement by remember { mutableStateOf<AchievementDto?>(null) }
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("阅读成就") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (achievements.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("加载中...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            val unlocked = achievements.count { it.unlocked }
            val total = achievements.size

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.EmojiEvents, null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(
                                    "已达成 $unlocked / $total 项成就",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { if (total > 0) unlocked.toFloat() / total else 0f },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }

                items(achievements) { achievement ->
                    AchievementCard(
                        achievement = achievement,
                        onShare = if (achievement.unlocked) {{ shareAchievement = achievement }} else null
                    )
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    // Share achievement dialog
    if (shareAchievement != null) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val ach = shareAchievement ?: return
        AlertDialog(
            onDismissRequest = { shareAchievement = null },
            title = { Text("分享成就") },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    AchievementShareCard(
                        achievementName = ach.name,
                        achievementDesc = ach.description,
                        categoryIcon = ach.category,
                        unlockedDate = ach.unlockedAt?.take(10) ?: "",
                        totalBooks = totalBooks,
                        totalMinutes = totalMinutes
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val shareText = "我在 Bookmate 解锁了成就「${ach.name}」！${ach.description}\n\n已读 ${totalBooks} 本书，阅读 ${totalMinutes/60}h${totalMinutes%60}m。\n以书会友，来找我一起读书吧！\nhttp://[REDACTED-SERVER-IP]:8080/"
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                    }
                    ctx.startActivity(android.content.Intent.createChooser(intent, "分享成就"))
                    shareAchievement = null
                }) { Text("分享") }
            },
            dismissButton = {
                TextButton(onClick = { shareAchievement = null }) { Text("取消") }
            }
        )
    }
}

@Composable
fun AchievementCard(achievement: AchievementDto, onShare: (() -> Unit)? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (achievement.unlocked) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    getAchievementIcon(achievement.category),
                    null,
                    tint = if (achievement.unlocked) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    achievement.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (achievement.unlocked) MaterialTheme.colorScheme.onSurface
                           else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    achievement.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (achievement.thresholdValue > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "目标: ${achievement.thresholdValue}${achievement.thresholdUnit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (achievement.unlocked && achievement.unlockedAt != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        achievement.unlockedAt.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (onShare != null) {
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.Send,
                                null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun getAchievementIcon(category: String) = when (category) {
    "入门" -> Icons.Outlined.Flag
    "阅读" -> Icons.Outlined.AutoStories
    "互动" -> Icons.Outlined.Edit
    "社交" -> Icons.Outlined.People
    "毅力" -> Icons.Outlined.LocalFireDepartment
    "探索" -> Icons.Outlined.Explore
    else -> Icons.Outlined.Star
}
