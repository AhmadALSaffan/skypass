package com.skypass.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Durations
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class SlideState { Ready, Working, Done }

/**
 * A runway: drag the plane to the end to confirm. Too deliberate to do by accident, which suits
 * paying. A plain tap only shows which way to slide; screen readers get an ordinary button.
 */
@Composable
fun SlideToConfirm(
    label: String,
    workingLabel: String,
    doneLabel: String,
    state: SlideState,
    enabled: Boolean,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = label,
) {
    val colors = SkypassTheme.colors
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val confirm by rememberUpdatedState(onConfirm)
    val ready = enabled && state == SlideState.Ready
    val slide = remember { Animatable(0f) }
    // The yellow spreads from the plane to the whole runway while working.
    val spread by animateFloatAsState(
        if (state == SlideState.Ready) 0f else 1f,
        tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate),
        label = "spread",
    )
    val fill by animateColorAsState(
        when {
            state == SlideState.Done -> colors.brand
            enabled || state != SlideState.Ready -> colors.accent
            else -> colors.boardRaised
        },
        tween(Durations.SLOW),
        label = "fill",
    )
    val onFill by animateColorAsState(
        when {
            state == SlideState.Done -> colors.onBrand
            enabled || state != SlideState.Ready -> colors.onAccent
            else -> colors.onBoard2
        },
        tween(Durations.SLOW),
        label = "onFill",
    )

    suspend fun hint() {
        slide.animateTo(0.14f, tween(260, easing = Motion.EmphasizedDecelerate))
        slide.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    // One nudge once the page has settled, to say that it slides.
    LaunchedEffect(ready) {
        if (ready) {
            delay(1_100)
            if (slide.value == 0f) hint()
        }
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(TrackHeight)
            .clip(Shapes.card)
            .background(colors.board)
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = when (state) {
                    SlideState.Ready -> description
                    SlideState.Working -> workingLabel
                    SlideState.Done -> doneLabel
                }
                if (ready) onClick { confirm(); true } else disabled()
            }
            .pointerInput(ready) { if (ready) detectTapGestures { scope.launch { hint() } } },
    ) {
        val density = LocalDensity.current
        val travel = with(density) { (maxWidth - ThumbWidth - Inset * 2).toPx() }.coerceAtLeast(1f)

        Row(
            Modifier
                .fillMaxSize()
                .padding(start = ThumbWidth + Inset, end = 14.dp)
                .graphicsLayer { alpha = (1f - slide.value * 1.8f).coerceIn(0f, 1f) * (1f - spread) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(label, style = SkypassTheme.typography.label, color = if (enabled) colors.onBoard else colors.onBoard2)
        }

        Box(
            Modifier.fillMaxSize().drawBehind {
                val inset = Inset.toPx()
                val thumb = ThumbWidth.toPx()
                val left = inset + travel * slide.value
                val cy = size.height / 2
                // Centre line behind the plane.
                if (left > inset + 1f) {
                    drawLine(
                        colors.accent.copy(alpha = 0.9f * (1f - spread)),
                        Offset(inset * 2, cy),
                        Offset(left - inset, cy),
                        2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())),
                    )
                }
                val l = left * (1f - spread)
                val r = (left + thumb) + (size.width - left - thumb) * spread
                val v = inset * (1f - spread)
                drawRoundRect(fill, Offset(l, v), Size(r - l, size.height - v * 2), CornerRadius(12.dp.toPx()))
            },
        )

        Box(
            Modifier
                .offset { IntOffset((Inset.toPx() + travel * slide.value).roundToInt(), 0) }
                .width(ThumbWidth)
                .height(TrackHeight)
                .graphicsLayer { alpha = 1f - spread }
                .draggable(
                    enabled = ready,
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch { slide.snapTo((slide.value + delta / travel).coerceIn(0f, 1f)) }
                    },
                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) },
                    onDragStopped = { velocity ->
                        // At the end, or thrown there from past halfway.
                        if (slide.value > 0.86f || (slide.value > 0.5f && velocity / travel > 2.5f)) {
                            slide.animateTo(1f, tween(Durations.FAST))
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            confirm()
                            // Back to the start under the fill, ready if the payment is refused or cancelled.
                            delay(Motion.SCREEN.toLong())
                        }
                        slide.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow))
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                SkypassIcons.Plane,
                contentDescription = null,
                tint = onFill,
                // Lifts its nose as it nears the end of the runway.
                modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = 90f - 38f * ((slide.value - 0.55f) / 0.45f).coerceIn(0f, 1f) },
            )
        }

        AnimatedContent(
            state,
            transitionSpec = { (fadeIn(tween(Durations.BASE)) + scaleIn(spring(dampingRatio = 0.6f), initialScale = 0.9f)) togetherWith fadeOut(tween(Durations.FAST)) },
            label = "slideState",
            modifier = Modifier.align(Alignment.Center),
        ) { s ->
            when (s) {
                SlideState.Ready -> Box(Modifier)
                SlideState.Working -> Working(workingLabel)
                SlideState.Done -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(SkypassIcons.Check, contentDescription = null, tint = colors.onBrand, modifier = Modifier.size(22.dp))
                    Text(doneLabel, style = SkypassTheme.typography.titleSm, color = colors.onBrand)
                }
            }
        }
    }
}

/** The plane crosses above the words until the answer comes. */
@Composable
private fun Working(label: String) {
    val colors = SkypassTheme.colors
    val fly by rememberInfiniteTransition(label = "working").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1_100, easing = LinearEasing)), label = "fly",
    )
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(44.dp).height(24.dp), contentAlignment = Alignment.CenterStart) {
            Icon(
                SkypassIcons.Plane,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(20.dp).graphicsLayer {
                    translationX = fly * 24.dp.toPx()
                    rotationZ = 90f
                    alpha = (fly * 5f).coerceAtMost(1f) * ((1f - fly) * 5f).coerceIn(0f, 1f)
                },
            )
        }
        Text(label, style = SkypassTheme.typography.label, color = colors.onAccent)
    }
}

private val TrackHeight = 64.dp
private val ThumbWidth = 72.dp
private val Inset = 5.dp
