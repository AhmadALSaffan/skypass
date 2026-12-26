package com.skypass.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * State for a full-height sheet that can't be swiped or tapped away while [locked] (saving,
 * booking). Ignoring the dismiss event alone isn't enough: the sheet would slide off while its
 * invisible window stays on top, blocking every touch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberLockableSheetState(locked: Boolean): SheetState {
    val isLocked by rememberUpdatedState(locked)
    val allowChange = remember { { value: SheetValue -> !(isLocked && value == SheetValue.Hidden) } }
    return rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = allowChange)
}
