package com.solitaire.freecell.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Material 3 Expressive spring press feedback modifier.
 */
fun Modifier.expressivePress(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    dampingRatio: Float = 0.48f,
    stiffness: Float = 520f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = dampingRatio, stiffness = stiffness),
        label = "expressivePressScale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Material 3 Expressive segmented/filter chip with morphing corner radius,
 * bouncy spring press physics, and tactile haptic feedback.
 */
@Composable
fun ExpressiveFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 36.dp,
    horizontalPadding: Dp = 12.dp,
    fontSizeSp: Float = 12f,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalSolitaireHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 480f),
        label = "expressiveChipCorner",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.46f, stiffness = 520f),
        label = "expressiveChipScale",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainer,
        animationSpec = tween(durationMillis = 160),
        label = "expressiveChipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        animationSpec = tween(durationMillis = 160),
        label = "expressiveChipContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.7f),
        animationSpec = tween(durationMillis = 160),
        label = "expressiveChipBorder",
    )

    Surface(
        onClick = {
            haptics?.selectionTick()
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .height(height)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
    ) {
        Box(
            modifier = Modifier.padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = contentColor,
                fontSize = fontSizeSp.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * In-window Material 3 Expressive modal dialog supporting live Predictive Back gestures,
 * springy entrance physics, and smooth animated dismissal.
 */
@Composable
fun ExpressiveModalDialog(
    onDismiss: () -> Unit,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    zIndex: Float = 200f,
    content: @Composable BoxScope.(requestDismiss: () -> Unit) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val enterScale = remember { Animatable(0.90f) }
    val enterAlpha = remember { Animatable(0f) }
    val backProgress = remember { Animatable(0f) }
    val commitExit = remember { Animatable(0f) }
    var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    var dismissStarted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            enterScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
            )
        }
        launch {
            enterAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            )
        }
    }

    fun requestDismiss() {
        if (dismissStarted) return
        dismissStarted = true
        scope.launch {
            commitExit.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
            )
            latestOnDismiss()
        }
    }

    PredictiveBackHandler(enabled = true) { progress ->
        try {
            progress.collect { event ->
                if (!dismissStarted && dismissOnBackPress) {
                    backSwipeEdge = event.swipeEdge
                    backProgress.snapTo(event.progress)
                }
            }
            if (dismissOnBackPress && !dismissStarted) {
                dismissStarted = true
                commitExit.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 185, easing = FastOutSlowInEasing),
                )
                latestOnDismiss()
            }
        } catch (_: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 480f),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(zIndex),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = backProgress.value.coerceIn(0f, 1f)
                    val c = commitExit.value.coerceIn(0f, 1f)
                    alpha = (enterAlpha.value * (1f - 0.72f * p) * (1f - c)).coerceIn(0f, 1f)
                }
                .background(Color.Black.copy(alpha = 0.54f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (dismissOnClickOutside) {
                            requestDismiss()
                        }
                    },
                ),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        val p = backProgress.value.coerceIn(0f, 1f)
                        val c = commitExit.value.coerceIn(0f, 1f)
                        val dir = if (backSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                        val scale = enterScale.value * (1f - 0.14f * p) * (1f - 0.12f * c)
                        scaleX = scale
                        scaleY = scale
                        translationX = dir * with(density) { (26.dp * p + 22.dp * c).toPx() }
                        translationY = with(density) { (10.dp * p).toPx() }
                        alpha = (enterAlpha.value * (1f - 0.14f * p) * (1f - c)).coerceIn(0f, 1f)
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { }
                    },
                contentAlignment = Alignment.Center,
            ) {
                content(::requestDismiss)
            }
        }
    }
}
