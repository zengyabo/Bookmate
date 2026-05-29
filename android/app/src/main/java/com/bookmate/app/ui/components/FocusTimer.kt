package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun FocusTimerOverlay(
    isActive: Boolean,
    onDismiss: () -> Unit,
    onSessionEnd: (minutes: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isActive) return

    var secondsElapsed by remember { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    var showSessionEnd by remember { mutableStateOf(false) }
    val targetMinutes = 25

    LaunchedEffect(isPaused) {
        while (true) {
            delay(1000L)
            if (!isPaused) {
                secondsElapsed++
                if (secondsElapsed >= targetMinutes * 60) {
                    showSessionEnd = true
                    return@LaunchedEffect
                }
            }
        }
    }

    val remainingSeconds = (targetMinutes * 60 - secondsElapsed).coerceAtLeast(0)
    val progress = secondsElapsed.toFloat() / (targetMinutes * 60)
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60

    val pulse by rememberInfiniteTransition(label = "focusPulse").animateFloat(
        initialValue = 0.95f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2000, easing = EaseInOutCubic), RepeatMode.Reverse),
        label = "pulseA"
    )

    if (showSessionEnd) {
        // Session end dialog — modal, blocks interaction
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xCC1A1814))
                .clickable(enabled = false) { },
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282420)),
                modifier = Modifier.padding(40.dp)
            ) {
                Column(
                    Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.Outlined.EmojiEvents, null,
                        tint = Color(0xFFFFB74D),
                        modifier = Modifier.size(56.dp)
                    )
                    Text("专注完成！", color = Color.White,
                        fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("本次阅读 $targetMinutes 分钟",
                        color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
                    Text("连续专注阅读是提升理解力的最佳方式",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp,
                        textAlign = TextAlign.Center)

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { onDismiss(); onSessionEnd(targetMinutes) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) { Text("记录并退出") }

                        Button(
                            onClick = {
                                secondsElapsed = 0
                                showSessionEnd = false
                                onSessionEnd(targetMinutes)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC56A3C))
                        ) { Text("再来一轮") }
                    }
                }
            }
        }
    } else {
        // Active timer — compact floating card at top, reader remains interactive below
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Card(
                modifier = Modifier
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .width(220.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xE6282420)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Pulse ring
                    Box(
                        modifier = Modifier.size(36.dp).scale(pulse),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFFC56A3C),
                            trackColor = Color.White.copy(alpha = 0.1f),
                            strokeWidth = 3.dp
                        )
                        Text(
                            "${minutes}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        String.format("%02d:%02d", minutes, seconds),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light
                    )

                    Spacer(Modifier.weight(1f))

                    // Pause/play
                    IconButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                            null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Close
                    IconButton(
                        onClick = {
                            onSessionEnd(secondsElapsed / 60)
                            onDismiss()
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Close, null,
                            tint = Color.White.copy(alpha = 0.5f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
