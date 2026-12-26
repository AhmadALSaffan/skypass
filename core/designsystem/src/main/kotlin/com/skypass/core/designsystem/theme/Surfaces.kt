package com.skypass.core.designsystem.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** A soft band of light that crosses a loading placeholder. [index] offsets siblings a little. */
fun Modifier.shimmer(index: Int = 0): Modifier = composed {
    val band = if (SkypassTheme.colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101114).copy(alpha = 0.07f)
    val sweep by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_300, delayMillis = 150, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep",
    )
    // Offscreen, so the band only lands on what the placeholder itself has drawn.
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
        drawContent()
        val width = size.width * 0.6f
        val x = -width + (size.width + width * 2) * sweep - index * width * 0.25f
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, band, Color.Transparent),
                start = Offset(x, 0f),
                end = Offset(x + width, width * 0.35f),
            ),
            blendMode = BlendMode.SrcAtop,
        )
    }
}

/** A photo that settles into its frame as it loads, instead of just appearing. */
fun Modifier.photoSettle(loaded: Boolean): Modifier = composed {
    val scale by animateFloatAsState(
        if (loaded) 1f else 1.08f,
        tween(900, easing = Motion.EmphasizedDecelerate),
        label = "photoSettle",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * A card that leans toward the finger and catches the light. The light also crosses it once when it
 * first appears. It never takes the touch, so scrolling and paging over the card still work.
 *
 * @param corner the card's corner radius, so the light stays inside it.
 * @param holographic pastel foil for white paper; otherwise a plain white gloss for dark cards.
 */
fun Modifier.tiltCard(corner: Dp, holographic: Boolean = false, maxDegrees: Float = 5f): Modifier = composed {
    val scope = rememberCoroutineScope()
    val lean = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(350)
        sweep.animateTo(1f, tween(1_100, easing = Motion.Emphasized))
    }
    val foil = remember(holographic) {
        if (holographic) {
            listOf(Color.Transparent, Color(0x668FB0FF), Color(0x66FFE27A), Color(0x66FFB3A0), Color.Transparent)
        } else {
            listOf(Color.Transparent, Color(0x33FFFFFF), Color.Transparent)
        }
    }
    pointerInput(Unit) {
        awaitEachGesture {
            fun leanTo(position: Offset) {
                val target = position.within(size)
                scope.launch { lean.animateTo(target, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
            }
            leanTo(awaitFirstDown(requireUnconsumed = false).position)
            while (true) {
                // Final pass: by now a scrolling parent has said whether it took the drag.
                val change = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull() ?: break
                if (!change.pressed || change.isConsumed) break
                leanTo(change.position)
            }
            scope.launch { lean.animateTo(Offset.Zero, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
        }
    }.graphicsLayer {
        rotationY = lean.value.x * maxDegrees
        rotationX = -lean.value.y * maxDegrees
        cameraDistance = 16f * density
    }.drawWithContent {
        drawContent()
        val touch = lean.value.getDistance().coerceIn(0f, 1f)
        val passing = sin(sweep.value * PI).toFloat()
        val light = maxOf(touch, passing)
        if (light > 0.01f) {
            val center = size.width * if (touch > passing) 0.5f + lean.value.x * 0.5f else sweep.value * 1.4f - 0.2f
            val half = size.width * 0.38f
            drawRoundRect(
                Brush.linearGradient(foil, start = Offset(center - half, 0f), end = Offset(center + half, half)),
                cornerRadius = CornerRadius(corner.toPx()),
                alpha = light,
            )
        }
    }
}

/** From pixels to -1..1 on both axes, measured from the centre. */
private fun Offset.within(size: IntSize) = Offset(
    ((x / size.width.coerceAtLeast(1) - 0.5f) * 2f).coerceIn(-1f, 1f),
    ((y / size.height.coerceAtLeast(1) - 0.5f) * 2f).coerceIn(-1f, 1f),
)
