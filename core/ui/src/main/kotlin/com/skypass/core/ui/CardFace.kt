package com.skypass.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.skypass.core.designsystem.component.PaymentLogo
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Archivo
import com.skypass.core.designsystem.theme.ArchivoNarrow
import com.skypass.core.designsystem.theme.ArchivoWide
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.domain.usecase.CardField
import com.skypass.core.model.PaymentMethodType

/** ISO/IEC 7810 ID-1: 85.60 × 53.98 mm. */
const val CARD_RATIO = 1.586f

private class CardSkin(val paper: Color, val ink: Color, val edge: Color = Color.Transparent)

private val White = Color(0xFFFFFFFF)
private val Black = Color(0xFF101114)
private val Signal = Color(0xFFFFC800)

/** One flat colour per network, so cards tell apart at a glance in a stack. */
private fun skinOf(network: PaymentMethodType?) = when (network) {
    null -> CardSkin(Color(0xFF26282E), White, Color(0x33FFFFFF))
    PaymentMethodType.Visa -> CardSkin(Color(0xFF1B45E6), White)
    PaymentMethodType.Mastercard -> CardSkin(Color(0xFF1C1E23), White, Color(0x24FFFFFF))
    PaymentMethodType.Amex -> CardSkin(Color(0xFF4B5262), White)
    PaymentMethodType.Discover -> CardSkin(Signal, Black)
    PaymentMethodType.GooglePay -> CardSkin(White, Black, Color(0x1F101114))
}

/** Print on a card doesn't grow with the phone's font size; the description carries the content. */
@Composable
private fun print(size: Int): TextUnit = (size / LocalDensity.current.fontScale).sp

/**
 * The front of a payment card: the network's colour, with the Skypass plane oversized and cropped
 * by the edge. Its name and last digits sit along the top, so a card still reads when only its top
 * edge shows in a [WalletStack].
 *
 * [active] outlines the part being typed on the Add a card page. [network] is null until the first
 * digits say which it is.
 */
@Composable
fun CardFront(
    network: PaymentMethodType?,
    label: String,
    number: String,
    holder: String,
    expiry: String?,
    modifier: Modifier = Modifier,
    tag: String? = null,
    active: CardField? = null,
) {
    val skin = skinOf(network)
    val paper by animateColorAsState(skin.paper, tween(420, easing = Motion.Emphasized), label = "paper")
    val ink by animateColorAsState(skin.ink, tween(420, easing = Motion.Emphasized), label = "ink")
    // The plane flies in again whenever the card changes network.
    val arrive = remember { Animatable(1f) }
    LaunchedEffect(network) {
        arrive.snapTo(0f)
        arrive.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
    }
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(CARD_RATIO)
            .clip(Shapes.hero)
            .background(paper)
            .border(1.dp, skin.edge, Shapes.hero)
            .clearAndSetSemantics {
                contentDescription = listOfNotNull(
                    label,
                    number.filter(Char::isDigit).takeLast(4).takeIf { it.isNotEmpty() && !label.endsWith(it) },
                    holder,
                    expiry?.takeIf { it.any(Char::isDigit) },
                    tag,
                ).joinToString(", ")
            },
    ) {
        Icon(
            SkypassIcons.Plane,
            contentDescription = null,
            tint = ink,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 62.dp, y = 58.dp)
                .size(238.dp)
                .graphicsLayer {
                    alpha = 0.10f * arrive.value.coerceIn(0f, 1f)
                    translationX = -(1f - arrive.value) * 150.dp.toPx()
                    translationY = (1f - arrive.value) * 110.dp.toPx()
                    rotationZ = 52f
                },
        )
        Row(
            Modifier.fillMaxWidth().height(CardPeek).padding(start = 18.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Google Pay's mark already says its name.
                if (network != PaymentMethodType.GooglePay) {
                    Text(
                        label,
                        style = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = print(15)),
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                if (tag != null) {
                    Text(
                        tag,
                        style = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.Bold, fontSize = print(11)),
                        color = ink,
                        maxLines = 1,
                        modifier = Modifier.border(1.dp, ink.copy(alpha = 0.45f), Shapes.xs).padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
            }
            AnimatedContent(
                targetState = network,
                transitionSpec = { (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.6f), initialScale = 0.8f)) togetherWith fadeOut(tween(100)) },
                label = "network",
            ) { n ->
                if (n != null) PaymentLogo(n, width = 48.dp, height = 32.dp) else Spacer(Modifier.height(32.dp))
            }
        }
        Column(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (number.isNotEmpty()) Slot(active == CardField.Number, ink) { TypedNumber(number, ink) }
            Row(verticalAlignment = Alignment.Bottom) {
                Slot(active == CardField.Holder, ink, Modifier.weight(1f, fill = false)) {
                    Printed(stringResource(if (network == PaymentMethodType.GooglePay) R.string.card_face_account else R.string.card_face_holder), holder, ink)
                }
                if (expiry != null) {
                    Slot(active == CardField.Expiry, ink) { Printed(stringResource(R.string.card_face_expires), expiry, ink) }
                }
            }
        }
    }
}

/** The back: the magnetic stripe and the security code. Amex prints its code on the front, but this is where people look. */
@Composable
fun CardBack(network: PaymentMethodType?, code: String, codeLength: Int, modifier: Modifier = Modifier) {
    val skin = skinOf(network)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(CARD_RATIO)
            .clip(Shapes.hero)
            .background(skin.paper)
            .border(1.dp, skin.edge, Shapes.hero)
            .clearAndSetSemantics { },
    ) {
        Box(Modifier.padding(top = 26.dp).fillMaxWidth().height(44.dp).background(Color(0xFF08090B)))
        Row(
            Modifier.align(Alignment.CenterStart).padding(start = 18.dp, end = 18.dp, top = 44.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f).height(40.dp).background(White.copy(alpha = 0.85f), RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp)),
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(4) { Box(Modifier.fillMaxWidth().height(2.dp).background(Black.copy(alpha = 0.10f))) }
            }
            Row(
                Modifier
                    .height(48.dp)
                    .background(White, RoundedCornerShape(8.dp))
                    .border(2.dp, Signal, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(codeLength) { i ->
                    Digit(if (i < code.length) '•' else '–', filled = i < code.length, ink = Black, size = 20)
                }
            }
        }
    }
}

/** A part of the card that lights up while it's being typed. */
@Composable
private fun Slot(active: Boolean, ink: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val edge by animateColorAsState(if (active) (if (ink == Black) Black else Signal) else Color.Transparent, tween(Motion.TAB), label = "slot")
    Box(modifier.border(2.dp, edge, Shapes.tile).padding(horizontal = 8.dp, vertical = 5.dp)) { content() }
}

/** Digits rise into place one by one; the ones still to come are dots. */
@Composable
private fun TypedNumber(number: String, ink: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        number.forEachIndexed { i, c ->
            key(i) { if (c == ' ') Spacer(Modifier.width(9.dp)) else Digit(c, filled = c != '•', ink = ink, size = 19) }
        }
    }
}

@Composable
private fun Digit(char: Char, filled: Boolean, ink: Color, size: Int) {
    AnimatedContent(
        targetState = char to filled,
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium)) { it / 2 } + fadeIn(tween(90))) togetherWith fadeOut(tween(70))
        },
        label = "digit",
    ) { (c, f) ->
        Text(
            c.toString(),
            style = TextStyle(fontFamily = ArchivoWide, fontWeight = FontWeight.Bold, fontSize = print(size), fontFeatureSettings = "tnum"),
            color = if (f) ink else ink.copy(alpha = 0.4f),
            maxLines = 1,
        )
    }
}

@Composable
private fun Printed(label: String, value: String, ink: Color) {
    Column {
        Text(
            label,
            style = TextStyle(fontFamily = ArchivoNarrow, fontWeight = FontWeight.Medium, fontSize = print(11)),
            color = ink.copy(alpha = 0.75f),
        )
        Text(
            value.uppercase(),
            style = TextStyle(fontFamily = Archivo, fontWeight = FontWeight.SemiBold, fontSize = print(14), letterSpacing = 0.02.em, fontFeatureSettings = "tnum"),
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** How much of a card shows above the one in front of it. */
val CardPeek = 56.dp
