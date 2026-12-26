package com.skypass.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SoftShadow
import com.skypass.core.designsystem.theme.pressScale
import com.skypass.core.designsystem.theme.softShadow
import com.skypass.core.model.PaymentMethodType

data class WalletCard(
    val key: String,
    val network: PaymentMethodType,
    val label: String,
    val number: String,
    val holder: String,
    val expiry: String?,
    val tag: String? = null,
    val dimmed: Boolean = false,
)

/**
 * Cards standing in a wallet: the [selected] one in front in full, the others behind it showing
 * their top edge. Tap an edge and that card drops to the front while the rest close up.
 */
@Composable
fun WalletStack(cards: List<WalletCard>, selected: String?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    if (cards.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val front = cards.firstOrNull { it.key == selected } ?: cards.first()
    // Back to front; the others keep their order.
    val order = cards.filter { it.key != front.key } + front
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val height by animateDpAsState(maxWidth / CARD_RATIO + CardPeek * (cards.size - 1), spring(stiffness = Spring.StiffnessMediumLow), label = "stackHeight")
        Box(Modifier.fillMaxWidth().height(height).selectableGroup()) {
            cards.forEach { card ->
                key(card.key) {
                    val place = order.indexOf(card)
                    val depth = order.lastIndex - place
                    val y by animateDpAsState(CardPeek * place, spring(dampingRatio = 0.78f, stiffness = 320f), label = "cardY")
                    val scale by animateFloatAsState(1f - 0.03f * depth.coerceAtMost(4), spring(dampingRatio = 0.8f, stiffness = 320f), label = "cardScale")
                    val interaction = remember { MutableInteractionSource() }
                    CardFront(
                        network = card.network,
                        label = card.label,
                        number = card.number,
                        holder = card.holder,
                        expiry = card.expiry,
                        tag = card.tag,
                        modifier = Modifier
                            .zIndex(place.toFloat())
                            .offset { androidx.compose.ui.unit.IntOffset(0, y.roundToPx()) }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            }
                            .pressScale(interaction, 0.985f)
                            .softShadow(SoftShadow.Card, Shapes.hero)
                            .selectable(card.key == front.key, interaction, indication = null, role = Role.RadioButton) {
                                if (card.key != front.key) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(card.key)
                            }
                            .alpha(if (card.dimmed) 0.55f else 1f),
                    )
                }
            }
        }
    }
}

/** "•••• •••• •••• 4242", spaced for [CardFront]. */
fun maskedNumber(last4: String): String = "•••• •••• •••• $last4"
