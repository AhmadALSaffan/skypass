package com.skypass.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.SkypassTheme
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

private const val FLAP_MS = 62
private const val FLAPS = 5
private const val FLAP_STAGGER_MS = 70L

/**
 * An airport code on a split-flap departure board. Each letter flips through a few others before it
 * lands, one after the next: when it first appears and whenever [text] changes.
 */
@Composable
fun FlapText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = SkypassTheme.typography.code,
    color: Color = SkypassTheme.colors.accent,
    tile: Color = SkypassTheme.colors.board,
) {
    val inspection = LocalInspectionMode.current
    // Scrolling away and back doesn't replay the arrival.
    var arrived by rememberSaveable { mutableStateOf(inspection) }
    LaunchedEffect(Unit) { arrived = true }
    val startBlank = remember { !arrived }
    Row(
        modifier.clearAndSetSemantics { contentDescription = text },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        text.forEachIndexed { index, letter ->
            key(index) { Flap(letter, index, startBlank, style, color, tile) }
        }
    }
}

@Composable
private fun Flap(target: Char, index: Int, startBlank: Boolean, style: TextStyle, color: Color, tile: Color) {
    var from by remember { mutableStateOf(if (startBlank) ' ' else target) }
    var to by remember { mutableStateOf(from) }
    val turn = remember { Animatable(1f) }
    LaunchedEffect(target) {
        if (to == target && from == target) return@LaunchedEffect
        delay(index * FLAP_STAGGER_MS)
        // The last few letters before the target, as the real drum would show them.
        for (left in FLAPS downTo 0) {
            from = to
            to = target.back(left)
            turn.snapTo(0f)
            turn.animateTo(1f, tween(if (left == 0) FLAP_MS * 2 else FLAP_MS, easing = LinearEasing))
        }
        from = target
    }
    val shown by remember { derivedStateOf { if (turn.value < 0.5f) from else to } }
    val size = with(LocalDensity.current) { style.fontSize.toDp() }
    Box(
        Modifier
            .width(size)
            .height(size * 1.36f)
            .background(tile, RoundedCornerShape(size * 0.16f))
            .drawWithContent {
                drawContent()
                // The hinge.
                drawLine(tile, Offset(0f, this.size.height / 2), Offset(this.size.width, this.size.height / 2), 1.dp.toPx())
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            shown.toString(),
            style = style.copy(fontSize = style.fontSize * 0.88f, letterSpacing = 0.sp),
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.graphicsLayer { scaleY = abs(cos(turn.value * PI)).toFloat().coerceAtLeast(0.04f) },
        )
    }
}

private fun Char.back(steps: Int): Char = when (this) {
    in 'A'..'Z' -> 'A' + Math.floorMod(this - 'A' - steps, 26)
    in '0'..'9' -> '0' + Math.floorMod(this - '0' - steps, 10)
    else -> this
}

/** A price whose digits roll to their new value; the ones that didn't change stay still. */
@Composable
fun RollingText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    val figures = remember(style) { style.copy(fontFeatureSettings = "tnum") }
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        text.forEachIndexed { index, char ->
            // Counted from the right, so the units stay the units when a digit is added.
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        (slideInVertically(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { it } + fadeIn(tween(Motion.TAB))) togetherWith
                            (slideOutVertically(tween(Motion.TAB)) { -it } + fadeOut(tween(Motion.EXIT)))
                    },
                    label = "roll",
                ) { Text(it.toString(), style = figures, color = color, maxLines = 1) }
            }
        }
    }
}
