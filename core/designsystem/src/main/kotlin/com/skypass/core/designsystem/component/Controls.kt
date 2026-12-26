package com.skypass.core.designsystem.component

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import kotlin.math.abs
import com.skypass.core.designsystem.theme.pressScale
import com.skypass.core.designsystem.theme.Motion
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Durations
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.designsystem.theme.SoftShadow
import com.skypass.core.designsystem.theme.softShadow

/** Segmented tabs (One way / Round trip / Multi-city). */
@Composable
fun SegmentedTabs(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val haptics = LocalHapticFeedback.current
    val position by animateFloatAsState(selectedIndex.toFloat(), spring(dampingRatio = 0.82f, stiffness = 520f), label = "segPosition")
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceSunken, Shapes.segmentTrack)
            .padding(4.dp),
    ) {
        // One thumb that slides between the options.
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .fillMaxWidth(1f / options.size)
                    .fillMaxHeight()
                    .graphicsLayer { translationX = position * size.width * direction }
                    .softShadow(SoftShadow.Segment, Shapes.segment)
                    .background(if (colors.isDark) colors.border else colors.surface, Shapes.segment),
            )
        }
        Row {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val fg by animateColorAsState(if (selected) colors.ink else colors.text2, tween(Durations.BASE), label = "segText")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(Shapes.segment)
                        .selectable(selected, remember { MutableInteractionSource() }, indication = null, role = Role.Tab) {
                            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = SkypassTheme.typography.labelSm, color = fg)
                }
            }
        }
    }
}

/** − value + stepper with 44dp square buttons. */
@Composable
fun CounterStepper(
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrement: Boolean = true,
    canIncrement: Boolean = true,
    decrementLabel: String = "Fewer",
    incrementLabel: String = "More",
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StepButton("−", decrementLabel, canDecrement, onDecrement)
        // The number rolls the way it's counting.
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                val up = if (targetState > initialState) 1 else -1
                (slideInVertically(tween(Durations.BASE, easing = Motion.EmphasizedDecelerate)) { up * it / 2 } + fadeIn(tween(Durations.BASE))) togetherWith
                    (slideOutVertically(tween(Durations.FAST)) { -up * it / 2 } + fadeOut(tween(Durations.FAST)))
            },
            label = "count",
        ) { count ->
            Text(
                count.toString(),
                style = SkypassTheme.typography.topBar,
                color = SkypassTheme.colors.ink,
                modifier = Modifier.width(22.dp),
                textAlign = TextAlign.Center,
            )
        }
        StepButton("+", incrementLabel, canIncrement, onIncrement)
    }
}

@Composable
private fun StepButton(glyph: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .pressScale(interaction, 0.92f)
            .size(44.dp)
            .clip(Shapes.stepper)
            .background(SkypassTheme.colors.surfaceSunken)
            .clickable(interaction, indication = null, enabled = enabled, onClickLabel = label, role = Role.Button) {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            glyph,
            style = SkypassTheme.typography.figureSm.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
            color = if (enabled) SkypassTheme.colors.ink else SkypassTheme.colors.borderStrong,
        )
    }
}

/**
 * 52×32 switch: cobalt when on, knob slides with a soft spring. Pass a null [onCheckedChange] when a
 * whole row is the switch (the row is then the touch target and the one accessibility node).
 */
@Composable
fun SkypassToggle(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val track by animateColorAsState(if (checked) colors.brand else colors.borderStrong, tween(Durations.BASE), label = "track")
    val knobX by animateDpAsState(
        if (checked) 22.dp else 2.dp,
        spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "knob",
    )
    Box(
        modifier
            .width(52.dp)
            .height(32.dp)
            .clip(Shapes.pill)
            .background(track)
            .then(if (onCheckedChange != null) Modifier.toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange) else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = knobX)
                .size(28.dp)
                .softShadow(SoftShadow.Segment, CircleShape)
                .background(Color.White, CircleShape),
        )
    }
}

/** Filter / sort chip: ink fill when selected, outlined otherwise. */
@Composable
fun FilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val bg by animateColorAsState(if (selected) colors.ink else Color.Transparent, tween(Durations.BASE), label = "chipBg")
    val fg by animateColorAsState(if (selected) colors.onInk else colors.ink, tween(Durations.BASE), label = "chipFg")
    val border by animateColorAsState(if (selected) colors.ink else colors.borderStrong, tween(Durations.BASE), label = "chipBorder")
    val interaction = remember { MutableInteractionSource() }
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .pressScale(interaction, 0.95f)
            .height(36.dp)
            .clip(Shapes.pill)
            .background(bg)
            .border(1.5.dp, border, Shapes.pill)
            .selectable(selected, interaction, indication = null, role = Role.Tab) {
                if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = SkypassTheme.typography.labelSm, color = fg)
    }
}

/** Sub-page top bar: 44dp back button, centred title (+ optional subtitle), optional action. */
@Composable
fun SkypassTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconCircleButton(SkypassIcons.ArrowLeft, "Back", onBack)
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = SkypassTheme.typography.topBar, color = SkypassTheme.colors.ink, textAlign = TextAlign.Center)
            if (subtitle != null) {
                Text(subtitle, style = SkypassTheme.typography.caption, color = SkypassTheme.colors.text2)
            }
        }
        if (action != null) action() else Spacer(Modifier.size(44.dp))
    }
}

/** Bottom navigation item spec. */
data class BottomBarItem(
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

/** The floating tab bar's height, without the gap around it or the system's navigation bar. */
val BottomBarHeight = 64.dp

/**
 * Icon-only tabs on a floating bar. The yellow marker stretches to the new tab, then catches up.
 *
 * Hold the bar, or drag along it, and the marker follows the finger with the tab's name above it.
 * Letting go opens the tab under the finger.
 */
@Composable
fun SkypassBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val haptics = LocalHapticFeedback.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val select by rememberUpdatedState(onSelect)
    val current by rememberUpdatedState(selectedIndex)
    // Where the finger is, counted in tabs; null when it isn't holding the bar.
    var held by remember { mutableStateOf<Float?>(null) }
    // The tab just let go on, until the screen behind the bar catches up.
    var landing by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(landing, selectedIndex) {
        if (landing == null) return@LaunchedEffect
        if (landing != selectedIndex) delay(LANDING_MS)
        landing = null
    }
    val holding = held != null
    val lit = held?.roundToInt() ?: landing ?: selectedIndex
    val target = held ?: (landing ?: selectedIndex).toFloat()
    // The same target on a quick and a slow spring: the marker spans the space between them.
    val quick by animateFloatAsState(target, spring(dampingRatio = 0.85f, stiffness = if (holding) 2600f else 700f), label = "quick")
    val slow by animateFloatAsState(target, spring(dampingRatio = 0.9f, stiffness = if (holding) 900f else 300f), label = "slow")
    val lift by animateFloatAsState(if (holding) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "lift")

    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = 1f + 0.025f * lift
                    scaleY = 1f + 0.05f * lift
                }
                .height(BottomBarHeight)
                .softShadow(SoftShadow.Float, Shapes.heroLg)
                .background(colors.board, Shapes.heroLg)
                .border(1.dp, if (colors.isDark) colors.border else colors.board, Shapes.heroLg)
                .drawBehind {
                    val slot = (size.width - BarInset.toPx() * 2) / items.size
                    val marker = Size((58 + 6 * lift).dp.toPx(), (48 + 4 * lift).dp.toPx())
                    val left = BarInset.toPx() + slot * minOf(quick, slow) + (slot - marker.width) / 2
                    val width = marker.width + slot * abs(quick - slow)
                    drawRoundRect(
                        colors.accent,
                        topLeft = Offset(if (rtl) size.width - left - width else left, (size.height - marker.height) / 2),
                        size = Size(width, marker.height),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                    )
                }
                .pointerInput(items.size, rtl) {
                    fun tabAt(x: Float): Float {
                        val slot = (size.width - BarInset.toPx() * 2) / items.size
                        val along = if (rtl) size.width - x else x
                        return ((along - BarInset.toPx()) / slot - 0.5f).coerceIn(0f, items.size - 1f)
                    }
                    fun follow(x: Float) {
                        val before = held?.roundToInt() ?: current
                        held = tabAt(x)
                        if (held?.roundToInt() != before) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                    awaitEachGesture {
                        // The initial pass, so once the bar is held the tabs under it never see a tap.
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var x = down.position.x
                        var lifted = false
                        withTimeoutOrNull(HOLD_MS) {
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    lifted = true
                                    break
                                }
                                x = change.position.x
                                if (abs(x - down.position.x) > viewConfiguration.touchSlop) break
                            }
                        }
                        // A plain tap: the tab handles it.
                        if (lifted) return@awaitEachGesture
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        follow(x)
                        try {
                            while (true) {
                                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                                val taken = change.isConsumed
                                change.consume()
                                if (taken) break
                                if (!change.pressed) {
                                    val tab = tabAt(change.position.x).roundToInt()
                                    if (tab != current) {
                                        landing = tab
                                        select(tab)
                                    }
                                    break
                                }
                                follow(change.position.x)
                            }
                        } finally {
                            held = null
                        }
                    }
                }
                .padding(horizontal = BarInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item -> BottomBarTab(item, index == selectedIndex, index == lit, holding) { onSelect(index) } }
        }
        // The name of the tab under the finger. It takes no room: it floats above the bar.
        if (lift > 0.01f) {
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val slot = (size.width - BarInset.toPx() * 2) / items.size
                        val center = BarInset.toPx() + slot * (quick + 0.5f)
                        translationX = (if (rtl) size.width - center else center) - size.width / 2
                        translationY = -(BottomBarHeight.toPx() / 2 + 26.dp.toPx()) + 14.dp.toPx() * (1f - lift)
                        alpha = lift.coerceIn(0f, 1f)
                        scaleX = 0.85f + 0.15f * lift
                        scaleY = 0.85f + 0.15f * lift
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    items[lit].label,
                    style = SkypassTheme.typography.labelSm,
                    color = colors.onInk,
                    maxLines = 1,
                    modifier = Modifier
                        .clearAndSetSemantics { }
                        .background(colors.ink, Shapes.pill)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

private val BarInset = 8.dp

/** How long a still finger takes to pick the marker up. A sideways drag picks it up at once. */
private const val HOLD_MS = 260L
private const val LANDING_MS = 600L

/** [lit] is where the marker is; [selected] is the open screen. They differ while the bar is held. */
@Composable
private fun RowScope.BottomBarTab(item: BottomBarItem, selected: Boolean, lit: Boolean, holding: Boolean, onClick: () -> Unit) {
    val colors = SkypassTheme.colors
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val tint by animateColorAsState(if (lit) colors.onAccent else colors.onBoard2, tween(if (holding) Durations.FAST else Durations.BASE), label = "tab")
    val grow by animateFloatAsState(if (lit && holding) 1.22f else 1f, spring(dampingRatio = 0.5f, stiffness = 600f), label = "grow")
    // The icon hops as the marker lands under it.
    val hop = remember { Animatable(0f) }
    LaunchedEffect(lit) {
        if (lit) {
            hop.animateTo(1f, tween(130, easing = Motion.EmphasizedDecelerate))
            hop.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium))
        } else {
            hop.snapTo(0f)
        }
    }
    Box(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .selectable(selected, interaction, indication = null, role = Role.Tab) {
                if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onClick()
            }
            .pressScale(interaction, 0.88f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (lit) item.selectedIcon else item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(22.dp).graphicsLayer {
            translationY = -7.dp.toPx() * hop.value
            rotationZ = -10f * hop.value
            scaleX = grow
            scaleY = grow
        })
    }
}
