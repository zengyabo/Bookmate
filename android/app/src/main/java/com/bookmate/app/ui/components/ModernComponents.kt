package com.bookmate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Inbox

/**
 * Card with 1dp surfaceVariant border and no shadow — per DESIGN.md spec.
 * 16dp radius, flat, hairline border for gentle separation.
 */
@Composable
fun ModernCard(
    modifier: Modifier = Modifier,
    elevation: CardElevation = CardElevation.Small,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val borderMod = Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)

    Card(
        modifier = modifier
            .then(borderMod)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onClick() }
                } else {
                    Modifier
                }
            )
            .clip(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        content()
    }
}

enum class CardElevation(val value: androidx.compose.ui.unit.Dp) {
    Small(0.dp),
    Medium(0.dp),
    Large(0.dp),
    ExtraLarge(0.dp)
}

/**
 * Solid-color accent button — warm primary.
 * The "colors" parameter accepts a list for legacy callers but only uses the first entry.
 */
@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Color> = listOf(MaterialTheme.colorScheme.primary),
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val bgColor = if (enabled) colors.firstOrNull() ?: MaterialTheme.colorScheme.primary
                 else MaterialTheme.colorScheme.surfaceVariant

    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor)
    ) {
        content()
    }
}

/**
 * Micro-interaction button with press-scale feedback.
 * Uses tween (no bounce), in line with the motion spec.
 */
@Composable
fun MicroInteractionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 150),
        label = "btnScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

enum class AppLoadState {
    LOADING,
    EMPTY,
    ERROR,
    NO_NETWORK
}

@Composable
fun AppStatePanel(
    state: AppLoadState,
    title: String,
    subtitle: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val icon = when (state) {
        AppLoadState.LOADING -> Icons.Outlined.HourglassTop
        AppLoadState.EMPTY -> Icons.Outlined.Inbox
        AppLoadState.ERROR -> Icons.Outlined.ErrorOutline
        AppLoadState.NO_NETWORK -> Icons.Outlined.CloudOff
    }

    val accent = when (state) {
        AppLoadState.LOADING -> MaterialTheme.colorScheme.secondary
        AppLoadState.EMPTY -> MaterialTheme.colorScheme.onSurfaceVariant
        AppLoadState.ERROR -> MaterialTheme.colorScheme.error
        AppLoadState.NO_NETWORK -> MaterialTheme.colorScheme.primary
    }

    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(30.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (onRetry != null && state != AppLoadState.LOADING) {
            OutlinedButton(onClick = onRetry) {
                Text("重试", fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PullToRefreshWrapper(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val state = rememberPullRefreshState(isRefreshing, onRefresh)
    Box(modifier.pullRefresh(state)) {
        content()
        PullRefreshIndicator(
            refreshing = isRefreshing,
            state = state,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        )
    }
}
