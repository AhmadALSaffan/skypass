package com.skypass.feature.home

import com.skypass.core.designsystem.theme.Motion
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.domain.usecase.DayPart
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

/** The sky behind the greeting: always dark enough for white text, and [top] meets the clock. */
internal class SkyColors(val top: Color, val middle: Color, val low: Color, val glow: Color)

internal fun skyColors(dayPart: DayPart) = when (dayPart) {
    DayPart.Morning -> SkyColors(Color(0xFF12309E), Color(0xFF1B45E6), Color(0xFF6C93FF), Color(0xFFFFC800))
    DayPart.Afternoon -> SkyColors(Color(0xFF0B4FB3), Color(0xFF1870D8), Color(0xFF6DB8F2), Color(0xFFFFD84D))
    DayPart.Evening -> SkyColors(Color(0xFF0B0C14), Color(0xFF1B2050), Color(0xFF7B3350), Color(0xFFFF9A52))
}

private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float)

private val Stars = listOf(
    Star(0.50f, 0.10f, 1.1f, 0.0f), Star(0.61f, 0.30f, 0.8f, 0.3f), Star(0.69f, 0.14f, 1.4f, 0.6f),
    Star(0.76f, 0.46f, 0.9f, 0.2f), Star(0.88f, 0.36f, 1.2f, 0.8f), Star(0.95f, 0.56f, 0.8f, 0.5f),
    Star(0.44f, 0.40f, 0.7f, 0.7f), Star(0.57f, 0.55f, 1.0f, 0.1f), Star(0.82f, 0.08f, 0.8f, 0.4f),
)

/**
 * Home's sky, coloured by the time of day: a low glow, drifting cloud (stars in the evening) and a
 * small plane crossing on its dashed route. [bottom] is where it ends on screen, in pixels; it's
 * read while drawing, so scrolling moves the sky without recomposing anything.
 */
@Composable
internal fun HomeSky(dayPart: DayPart, statusBar: Dp, bottom: () -> Float, modifier: Modifier = Modifier) {
    val sky = remember(dayPart) { skyColors(dayPart) }
    val plane = rememberVectorPainter(SkypassIcons.Plane)
    val transition = rememberInfiniteTransition(label = "sky")
    val flight = transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(11_000, delayMillis = 900, easing = LinearEasing), RepeatMode.Restart), label = "flight",
    )
    val drift = transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(1_600, delayMillis = 150, easing = Motion.EmphasizedDecelerate)) }
    val route = remember { Path() }
    val outline = remember { Path() }
    val measure = remember { PathMeasure() }

    Canvas(modifier) {
        val end = bottom()
        if (end <= 0f) return@Canvas
        val corner = CornerRadius(36.dp.toPx())
        outline.rewind()
        outline.addRoundRect(RoundRect(0f, 0f, size.width, end, bottomLeftCornerRadius = corner, bottomRightCornerRadius = corner))
        clipPath(outline) {
            val scene = statusBar.toPx() + 270.dp.toPx()
            drawRect(Brush.verticalGradient(listOf(sky.top, sky.middle, sky.low), startY = statusBar.toPx(), endY = scene), size = Size(size.width, end))
            // The scenery leaves more slowly than the page: it's further away.
            translate(top = ((end - scene) * 0.45f).coerceAtMost(0f)) {
                // The sun (or the moon) climbs from behind the search card as Home opens.
                val glowAt = Offset(size.width * 0.80f, statusBar.toPx() + (152f + 80f * (1f - rise.value)).dp.toPx())
                val glowRadius = 118.dp.toPx()
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = if (dayPart == DayPart.Evening) 0.22f else 0.45f), Color.White.copy(alpha = 0f)), glowAt, glowRadius), glowRadius, glowAt)
                drawCircle(if (dayPart == DayPart.Evening) Color(0xFFFFF1D6) else sky.glow, 40.dp.toPx(), glowAt)
                if (dayPart == DayPart.Evening) stars(drift.value, scene) else clouds(drift.value, scene)

                val y = statusBar.toPx()
                route.rewind()
                route.moveTo(size.width * 0.44f, y + 162.dp.toPx())
                route.quadraticTo(size.width * 0.70f, y + 62.dp.toPx(), size.width * 1.06f, y + 92.dp.toPx())
                drawPath(
                    route,
                    Color.White.copy(alpha = 0.30f),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 6.dp.toPx()))),
                )
                measure.setPath(route, false)
                val at = measure.length * flight.value
                val position = measure.getPosition(at)
                val tangent = measure.getTangent(at)
                val side = 20.dp.toPx()
                translate(position.x - side / 2, position.y - side / 2) {
                    // The icon points up; turn its nose along the route.
                    rotate(atan2(tangent.y, tangent.x) * 180f / PI.toFloat() + 90f, Offset(side / 2, side / 2)) {
                        with(plane) {
                            draw(Size(side, side), alpha = (flight.value * 6f).coerceIn(0f, 1f), colorFilter = ColorFilter.tint(Color.White))
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.stars(drift: Float, scene: Float) = Stars.forEach { star ->
    val twinkle = 0.45f + 0.45f * sin((drift * 3f + star.phase) * 2f * PI.toFloat())
    drawCircle(Color.White.copy(alpha = twinkle.coerceIn(0.1f, 0.9f)), star.radius.dp.toPx(), Offset(size.width * star.x, scene * (0.12f + star.y * 0.62f)))
}

private fun DrawScope.clouds(drift: Float, scene: Float) {
    fun cloud(x: Float, y: Float, width: Float, alpha: Float) {
        val w = size.width * width
        val h = w * 0.20f
        val left = size.width * x
        val top = scene * y
        val color = Color.White.copy(alpha = alpha)
        val puffs = Path().apply {
            addRoundRect(RoundRect(left, top, left + w, top + h, CornerRadius(h / 2)))
            val bump = Path().apply { addRoundRect(RoundRect(left + w * 0.24f, top - h * 0.75f, left + w * 0.66f, top + h * 0.9f, CornerRadius(h))) }
            op(this, bump, androidx.compose.ui.graphics.PathOperation.Union)
        }
        drawPath(puffs, color)
    }
    cloud(0.58f + 0.06f * drift, 0.33f, 0.30f, 0.10f)
    cloud(0.40f - 0.05f * drift, 0.60f, 0.22f, 0.07f)
}
