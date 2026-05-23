package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs

/**
 * 2026 3D 图书封面 - 带翻转和阴影效果
 */
@Composable
fun BookCover3D(
    imageUrl: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    title: String = "",
    showTitle: Boolean = true
) {
    var isFlipped by remember { mutableStateOf(false) }
    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "coverRotation"
    )
    
    val shadowOffset = remember { Animatable(0f) }
    LaunchedEffect(isFlipped) {
        shadowOffset.animateTo(
            targetValue = if (isFlipped) 0f else 8f,
            animationSpec = tween(300)
        )
    }
    
    Box(
        modifier = modifier
            .graphicsLayer(
                rotationY = rotationY,
                cameraDistance = 12f * androidx.compose.ui.unit.Density(1f).density
            )
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(8.dp),
                clip = false
            )
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isFlipped = !isFlipped
                        onClick()
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        if (rotationY <= 90f) {
            Image(
                painter = rememberAsyncImagePainter(imageUrl),
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title.ifBlank { "点击查看详情" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 2026 悬浮卡片 - 跟随手指产生 3D 倾斜效果
 */
@Composable
fun TiltCard(
    modifier: Modifier = Modifier,
    maxTilt: Float = 15f,
    content: @Composable () -> Unit
) {
    var tiltX by remember { mutableStateOf(0f) }
    var tiltY by remember { mutableStateOf(0f) }
    
    val animatedTiltX by animateFloatAsState(
        targetValue = tiltX,
        animationSpec = tween(200),
        label = "tiltX"
    )
    val animatedTiltY by animateFloatAsState(
        targetValue = tiltY,
        animationSpec = tween(200),
        label = "tiltY"
    )
    
    Box(
        modifier = modifier
            .graphicsLayer(
                rotationX = animatedTiltX,
                rotationY = animatedTiltY,
                cameraDistance = 12f * androidx.compose.ui.unit.Density(1f).density
            )
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        tiltX = 0f
                        tiltY = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    tiltX = (tiltX - dragAmount.y * 0.1f).coerceIn(-maxTilt, maxTilt)
                    tiltY = (tiltY + dragAmount.x * 0.1f).coerceIn(-maxTilt, maxTilt)
                }
            }
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(16.dp),
                clip = false
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

/**
 * 2026 视差滚动卡片
 */
@Composable
fun ParallaxCard(
    modifier: Modifier = Modifier,
    scrollOffset: Float = 0f,
    parallaxFactor: Float = 0.5f,
    content: @Composable () -> Unit
) {
    val parallaxOffset = scrollOffset * parallaxFactor
    
    Box(
        modifier = modifier
            .graphicsLayer(
                translationY = parallaxOffset,
                scaleX = 1f - abs(parallaxOffset) * 0.0005f,
                scaleY = 1f - abs(parallaxOffset) * 0.0005f
            )
            .shadow(
                elevation = (8f - abs(parallaxOffset) * 0.1f).coerceAtLeast(2f).dp,
                shape = RoundedCornerShape(16.dp),
                clip = false
            )
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

/**
 * 2026 图书封面堆叠效果
 */
@Composable
fun StackedBookCovers(
    imageUrls: List<String>,
    modifier: Modifier = Modifier,
    maxVisible: Int = 3
) {
    val visibleUrls = imageUrls.take(maxVisible)
    
    Box(modifier = modifier) {
        visibleUrls.reversed().forEachIndexed { index, url ->
            val offset = (visibleUrls.size - 1 - index)
            Box(
                modifier = Modifier
                    .offset(x = (offset * 8).dp, y = (offset * 4).dp)
                    .size(width = 80.dp, height = 120.dp)
                    .shadow(
                        elevation = (4 + offset * 2).dp,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Image(
                    painter = rememberAsyncImagePainter(url),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
