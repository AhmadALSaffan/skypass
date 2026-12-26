package com.skypass.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How much of a tab screen's bottom edge the floating tab bar covers. Lists pad their end by this. */
val LocalBottomBarInset = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * How many things on screen are dark behind the clock. The activity reads it. A count, because
 * screens overlap during a transition and a page can open over another: one leaving mustn't undo the other.
 */
val LocalDarkStatusBar = staticCompositionLocalOf<MutableIntState> { mutableIntStateOf(0) }

/** White status bar icons while [dark]; back to the theme's own when it isn't or the screen leaves. */
@Composable
fun DarkStatusBar(dark: Boolean) {
    val state = LocalDarkStatusBar.current
    DisposableEffect(state, dark) {
        if (dark) state.intValue++
        onDispose { if (dark) state.intValue-- }
    }
}
