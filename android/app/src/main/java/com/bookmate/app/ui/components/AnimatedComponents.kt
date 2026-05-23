package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Parallax title that scales down slightly on scroll.
 */
@Composable
fun AnimatedTitle(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 28.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    color: Color = MaterialTheme.colorScheme.onSurface,
    scrollOffset: Float = 0f
) {
    val parallaxOffset = scrollOffset * 0.3f
    val scale = (1f - (scrollOffset * 0.0005f)).coerceIn(0.8f, 1f)

    Text(
        text = text,
        modifier = modifier
            .graphicsLayer(
                translationY = parallaxOffset,
                scaleX = scale,
                scaleY = scale
            ),
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        textAlign = TextAlign.Center
    )
}

/**
 * Accent-colored heading — solid color, no gradient.
 * The `gradientColors` parameter accepts a list for legacy callers; only the first color is used.
 */
@Composable
fun GradientText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 24.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    gradientColors: List<Color> = listOf(MaterialTheme.colorScheme.primary),
    fontStyle: FontStyle? = null,
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        lineHeight = lineHeight,
        color = gradientColors.firstOrNull() ?: MaterialTheme.colorScheme.primary
    )
}

/**
 * Typewriter reveal animation for text.
 */
@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    charDelay: Long = 50
) {
    var visibleChars by remember { mutableStateOf(0) }

    LaunchedEffect(text) {
        visibleChars = 0
        text.forEachIndexed { index, _ ->
            kotlinx.coroutines.delay(charDelay)
            visibleChars = index + 1
        }
    }

    Text(
        text = text.take(visibleChars),
        modifier = modifier,
        fontSize = fontSize,
        color = color
    )
}

/**
 * Pulsing dot indicator — e.g. for live/online status.
 */
@Composable
fun PulseIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 12.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier.size(size * 2),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier.size(size * 2)
        ) {
            drawCircle(
                color = color.copy(alpha = alpha),
                radius = size.toPx() * scale
            )
        }
        Canvas(
            modifier = Modifier.size(size)
        ) {
            drawCircle(color = color)
        }
    }
}

/**
 * Shimmer skeleton loader — uses warm surfaceVariant tones, not generic grey.
 */
@Composable
fun ShimmerLoading(
    modifier: Modifier = Modifier,
    shape: androidx.compose.foundation.shape.RoundedCornerShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
) {
    val baseColor = MaterialTheme.colorScheme.surfaceVariant
    val shimmerColors = listOf(
        baseColor.copy(alpha = 0.8f),
        baseColor.copy(alpha = 0.3f),
        baseColor.copy(alpha = 0.8f)
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerTranslate"
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim, translateAnim),
        end = Offset(translateAnim + 200f, translateAnim + 200f)
    )

    Box(
        modifier = modifier
            .background(brush, shape)
    )
}
