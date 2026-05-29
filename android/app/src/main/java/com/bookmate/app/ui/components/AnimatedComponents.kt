package com.bookmate.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
    val brush = Brush.linearGradient(gradientColors)
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        lineHeight = lineHeight,
        style = TextStyle(brush = brush)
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

// ── Sci-Fi stats components ──

object SciFiColors {
    val Bg = Color(0xFF080C18)
    val CardBg = Color(0xFF111827)
    val Cyan = Color(0xFF00E5FF)
    val CyanDim = Color(0xFF00838F)
    val Purple = Color(0xFFB388FF)
    val Green = Color(0xFF69F0AE)
    val Border = Color(0xFF1E293B)
    val BorderGlow = Color(0xFF0D7377)
    val Text = Color(0xFFE0E0E0)
    val TextDim = Color(0xFF64748B)
    val OverlayCyan = Color(0x1800E5FF)
}

@Composable
fun SciFiRevealCard(
    revealed: Boolean,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    hiddenHint: String = "TAP TO DECRYPT",
    content: @Composable () -> Unit
) {
    val glowAlpha by animateFloatAsState(
        targetValue = if (revealed) 0.6f else 0.15f,
        animationSpec = tween(600),
        label = "glowAlpha"
    )

    val scanOffset by rememberInfiniteTransition(label = "scanLine").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
        label = "scanY"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                // Glow border
                drawRoundRect(
                    color = SciFiColors.Cyan.copy(alpha = glowAlpha),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            .border(1.dp, SciFiColors.Border, RoundedCornerShape(14.dp))
            .background(SciFiColors.CardBg)
            .clickable { if (!revealed) onReveal() }
    ) {
        Box {
            content()

            if (!revealed) {
                // Scanning overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SciFiColors.CardBg.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center
                ) {
                    // Scan line
                    Canvas(Modifier.fillMaxSize()) {
                        val y = scanOffset * size.height
                        drawLine(
                            color = SciFiColors.Cyan.copy(alpha = 0.3f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2f
                        )
                        // gradient below scan line
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(
                                    SciFiColors.Cyan.copy(alpha = 0.08f),
                                    SciFiColors.Cyan.copy(alpha = 0f)
                                ),
                                startY = y,
                                endY = y + 80f
                            ),
                            topLeft = Offset(0f, y),
                            size = androidx.compose.ui.geometry.Size(size.width, 80f)
                        )
                    }

                    // Hidden content indicator
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (label.isNotEmpty()) {
                            Text(
                                label,
                                color = SciFiColors.Cyan.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 2.sp
                            )
                        }
                        Icon(
                            Icons.Outlined.Lock,
                            null,
                            tint = SciFiColors.Cyan.copy(alpha = 0.4f),
                            modifier = Modifier.size(28.dp)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.TouchApp,
                                null,
                                tint = SciFiColors.Cyan.copy(alpha = 0.5f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                hiddenHint,
                                color = SciFiColors.Cyan.copy(alpha = 0.5f),
                                fontSize = 11.sp,
                                letterSpacing = 1.sp
                            )
                        }
                        // Glitch text — fake encrypted chars
                        Text(
                            "▓▓▓▓ ▓▓▓▓▓▓ ▓▓▓▓",
                            color = SciFiColors.Cyan.copy(alpha = 0.2f),
                            fontSize = 10.sp,
                            letterSpacing = 3.sp,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SciFiSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    accentColor: Color = SciFiColors.Cyan
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(Modifier.size(14.dp)) {
            // Small hex/tech indicator
            drawCircle(
                color = accentColor.copy(alpha = 0.3f),
                radius = size.minDimension / 2
            )
            drawCircle(
                color = accentColor,
                radius = 3.dp.toPx()
            )
            drawLine(
                color = accentColor.copy(alpha = 0.4f),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f))
            )
        }
        Text(
            title,
            color = accentColor.copy(alpha = 0.85f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun SciFiStatValue(
    value: String,
    revealed: Boolean,
    modifier: Modifier = Modifier,
    unit: String = "",
    accentColor: Color = SciFiColors.Cyan
) {
    val alpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.3f,
        animationSpec = tween(400),
        label = "valueAlpha"
    )

    Column(
        modifier = modifier.graphicsLayer(
            alpha = alpha
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (revealed) value else "---",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            letterSpacing = 1.sp
        )
        if (unit.isNotEmpty()) {
            Text(
                unit,
                fontSize = 11.sp,
                color = SciFiColors.TextDim,
                letterSpacing = 1.sp
            )
        }
    }
}
