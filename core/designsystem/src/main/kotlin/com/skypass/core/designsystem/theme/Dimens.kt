package com.skypass.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Corner radii from the board. */
object Shapes {
    val pill = RoundedCornerShape(percent = 50)
    val xs = RoundedCornerShape(8.dp)
    val chip = RoundedCornerShape(8.dp)
    val tile = RoundedCornerShape(10.dp)
    val stepper = RoundedCornerShape(10.dp)
    val segmentTrack = RoundedCornerShape(12.dp)
    val segment = RoundedCornerShape(9.dp)
    val sm = RoundedCornerShape(12.dp)
    /** Primary buttons, input fields. */
    val button = RoundedCornerShape(14.dp)
    val field = RoundedCornerShape(12.dp)
    val fieldGroup = RoundedCornerShape(14.dp)
    /** Content cards, tiles, seat map. */
    val card = RoundedCornerShape(16.dp)
    /** Ticket cards. */
    val ticket = RoundedCornerShape(18.dp)
    /** Hero cards: search card, hotel card, card preview, boarding pass. */
    val hero = RoundedCornerShape(20.dp)
    val heroLg = RoundedCornerShape(22.dp)
    val illustration = RoundedCornerShape(24.dp)
    /** Seats: rounder backrest on top. */
    val seat = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
}

object Spacing {
    val xxs = 4.dp
    val xs = 6.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    /** Screen side gutter. */
    val gutter = 20.dp
    /** Onboarding / sign-in side gutter. */
    val gutterWide = 24.dp
    val xl = 24.dp
    val xxl = 32.dp
    /** Minimum touch target. */
    val touch = 44.dp
}

object Durations {
    const val FAST = 120
    const val BASE = 200
    const val SLOW = 320
    const val COLOR = 400
    const val BAR = 600
}
