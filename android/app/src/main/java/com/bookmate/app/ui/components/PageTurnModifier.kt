package com.bookmate.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

/**
 * Provides a book-like page-turn transition for AnimatedContent.
 * Call in transitionSpec and pass the direction (true = forward, false = backward).
 */
fun pageTurnTransitionSpec(
    forward: Boolean
): (AnimatedContentTransitionScope<Int>.() -> ContentTransform) = {
    val dir = if (forward) 1 else -1

    (slideInHorizontally(animationSpec = tween(400, easing = EaseInOutCubic)) { width ->
        dir * (width / 2)
    } + fadeIn(animationSpec = tween(300, easing = LinearEasing))
        + scaleIn(initialScale = 0.94f, animationSpec = tween(400, easing = EaseInOutCubic))) togetherWith
        (slideOutHorizontally(animationSpec = tween(400, easing = EaseInOutCubic)) { width ->
            -dir * (width / 2)
        } + fadeOut(animationSpec = tween(200, easing = LinearEasing))
        + scaleOut(targetScale = 0.94f, animationSpec = tween(400, easing = EaseInOutCubic)))
}

/**
 * A 3D page-flip container using graphicsLayer rotationY.
 * Wraps content with a physical book-flip feel — the page pivots
 * from the left/right edge with a spine shadow.
 */
@Composable
fun PageFlipContainer(
    pageIndex: Int,
    forward: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val rotationYAnim = remember { Animatable(if (forward) -90f else 90f) }
    val currentRotationY by rotationYAnim.asState()

    LaunchedEffect(pageIndex) {
        rotationYAnim.snapTo(if (forward) -90f else 90f)
        rotationYAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(450, easing = EaseInOutCubic)
        )
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                rotationY = currentRotationY
                cameraDistance = 12f * density
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (forward) 0f else 1f,
                    pivotFractionY = 0.5f
                )
            }
            .drawWithContent {
                drawContent()
                val shadowWidth = size.width * 0.08f
                val shadowAlpha = (1f - abs(currentRotationY / 90f)).coerceIn(0f, 0.6f)
                val x = if (forward) 0f else size.width - shadowWidth

                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = shadowAlpha),
                            Color.Black.copy(alpha = 0f)
                        ),
                        startX = if (forward) x else x + shadowWidth,
                        endX = if (forward) x + shadowWidth else x
                    ),
                    topLeft = Offset(x, 0f),
                    size = Size(shadowWidth, size.height)
                )
            }
    ) {
        content()
    }
}
