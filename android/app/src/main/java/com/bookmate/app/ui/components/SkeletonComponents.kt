package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerTranslate"
    )

    return Brush.linearGradient(
        colors = listOf(
            androidx.compose.ui.graphics.Color(0xFFE8E5DE),
            androidx.compose.ui.graphics.Color(0xFFF5F3ED),
            androidx.compose.ui.graphics.Color(0xFFE8E5DE)
        ),
        start = Offset(translateAnim - 200f, 0f),
        end = Offset(translateAnim, 0f)
    )
}

@Composable
fun SkeletonBox(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    radius: Dp = 8.dp
) {
    Box(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(rememberShimmerBrush())
    )
}

@Composable
fun SkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(rememberShimmerBrush())
    )
}

@Composable
fun SkeletonBookCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier.width(140.dp)) {
        SkeletonBox(width = 140.dp, height = 200.dp, radius = 10.dp)
        Spacer(Modifier.height(10.dp))
        SkeletonBox(width = 120.dp, height = 14.dp, radius = 4.dp)
        Spacer(Modifier.height(6.dp))
        SkeletonBox(width = 80.dp, height = 12.dp, radius = 4.dp)
    }
}

@Composable
fun SkeletonPostCard(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            SkeletonCircle(40.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                SkeletonBox(width = 100.dp, height = 14.dp, radius = 4.dp)
                Spacer(Modifier.height(4.dp))
                SkeletonBox(width = 60.dp, height = 10.dp, radius = 4.dp)
            }
        }
        Spacer(Modifier.height(10.dp))
        SkeletonBox(width = Dp.Unspecified, height = 14.dp, radius = 4.dp, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        SkeletonBox(width = Dp.Unspecified, height = 14.dp, radius = 4.dp, modifier = Modifier.fillMaxWidth(0.7f))
    }
}

@Composable
fun SkeletonHomeGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        SkeletonBox(width = 140.dp, height = 22.dp, radius = 4.dp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBookCard() }
        }
        Spacer(Modifier.height(24.dp))
        SkeletonBox(width = 140.dp, height = 22.dp, radius = 4.dp, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBookCard() }
        }
    }
}

@Composable
fun SkeletonShelfGrid(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBox(width = 110.dp, height = 160.dp, radius = 10.dp, modifier = Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) { SkeletonBox(width = 110.dp, height = 160.dp, radius = 10.dp, modifier = Modifier.weight(1f)) }
        }
    }
}
