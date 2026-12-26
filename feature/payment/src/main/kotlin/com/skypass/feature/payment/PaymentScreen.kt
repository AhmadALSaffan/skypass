package com.skypass.feature.payment

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skypass.core.designsystem.component.DashedRoute
import com.skypass.core.designsystem.component.FlapText
import com.skypass.core.designsystem.component.IconCircleButton
import com.skypass.core.designsystem.component.Perforation
import com.skypass.core.designsystem.component.RollingText
import com.skypass.core.designsystem.component.SkypassTextButton
import com.skypass.core.designsystem.component.SlideState
import com.skypass.core.designsystem.component.SlideToConfirm
import com.skypass.core.designsystem.component.Spinner
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.DarkStatusBar
import com.skypass.core.designsystem.theme.LocalCurrency
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.designsystem.theme.draw
import com.skypass.core.designsystem.theme.money
import com.skypass.core.designsystem.theme.reveal
import com.skypass.core.designsystem.theme.shimmer
import com.skypass.core.model.BookingError
import com.skypass.core.model.DisplayCurrency
import com.skypass.core.model.LegSelection
import com.skypass.core.model.PaymentMethod
import com.skypass.core.ui.AddCardFlow
import com.skypass.core.ui.LocalUserVerifier
import com.skypass.core.ui.VerifyResult
import com.skypass.core.ui.WalletCard
import com.skypass.core.ui.WalletStack
import com.skypass.core.ui.maskedNumber
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

private val LegDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

@Composable
fun PaymentRoute(
    onBack: () -> Unit,
    onPaid: (List<String>) -> Unit,
    viewModel: PaymentViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val paid by rememberUpdatedState(onPaid)
    val verifier = LocalUserVerifier.current
    val scope = rememberCoroutineScope()
    val confirmTitle = stringResource(R.string.payment_confirm_title)
    val confirmSubtitle = stringResource(R.string.payment_confirm_subtitle, money(uiState.price.totalUsd))
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PaymentEffect.Paid -> paid(effect.bookingIds)
            }
        }
    }
    PaymentScreen(
        uiState = uiState,
        onEvent = { event ->
            // With the biometric lock on, paying needs the person's fingerprint, face or screen lock.
            if (event == PaymentEvent.Pay && uiState.confirmWithBiometric) {
                scope.launch {
                    when (verifier.verify(confirmTitle, confirmSubtitle)) {
                        VerifyResult.Verified, VerifyResult.Unavailable -> viewModel.onEvent(event)
                        VerifyResult.Cancelled -> Unit
                    }
                }
            } else {
                viewModel.onEvent(event)
            }
        },
        onBack = onBack,
    )
}

/**
 * Checkout: the trip on a departure board, the wallet to pay from, the receipt, and a runway to
 * slide along to pay.
 */
@Composable
internal fun PaymentScreen(uiState: PaymentUiState, onEvent: (PaymentEvent) -> Unit, onBack: () -> Unit) {
    // Leaving now would hide whether the trip was paid.
    val paying = uiState.payState != PayState.Idle
    BackHandler(enabled = paying) {}
    val colors = SkypassTheme.colors
    DarkStatusBar(true)
    Box(Modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize()) {
            Board(uiState, onBack = { if (!paying) onBack() })
            if (uiState.error != null) {
                Column(Modifier.weight(1f).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(stringResource(R.string.payment_load_error), style = SkypassTheme.typography.title, color = colors.ink)
                    SkypassTextButton(stringResource(R.string.payment_retry), { onEvent(PaymentEvent.Retry) }, color = colors.brand)
                }
            } else {
                val scroll = rememberScrollState()
                // The reason sits right above the runway, so it's seen wherever the page is scrolled.
                Column(Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 24.dp)) {
                    Wallet(uiState, onEvent, Modifier.reveal(1))
                    Spacer(Modifier.height(28.dp))
                    Receipt(uiState, onEvent, Modifier.reveal(2))
                }
                Footer(uiState, onEvent)
            }
        }
        AddCardFlow(
            form = uiState.cardForm,
            onChange = { onEvent(PaymentEvent.UpdateCard(it)) },
            onSave = { onEvent(PaymentEvent.SaveCard) },
            onDismiss = { onEvent(PaymentEvent.DismissAddCard) },
            saveLabel = stringResource(R.string.payment_save_card),
        )
    }
}

/** What's being paid for, on a departure board. */
@Composable
private fun Board(uiState: PaymentUiState, onBack: () -> Unit) {
    val colors = SkypassTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(if (colors.isDark) colors.surface else colors.board, RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircleButton(SkypassIcons.ArrowLeft, "Back", onBack, container = colors.boardRaised, tint = colors.onBoard)
            Text(
                stringResource(R.string.payment_title),
                style = SkypassTheme.typography.topBar,
                color = colors.onBoard,
                modifier = Modifier.weight(1f).semantics { heading() },
                textAlign = TextAlign.Center,
            )
            Text(stringResource(R.string.payment_step), style = SkypassTheme.typography.mono, color = colors.onBoard2, modifier = Modifier.width(44.dp), textAlign = TextAlign.End)
        }
        if (uiState.legs.isEmpty()) {
            if (uiState.error == null) {
                Box(Modifier.fillMaxWidth().height(62.dp).shimmer().background(colors.boardRaised, Shapes.tile))
            }
        } else {
            uiState.legs.forEach { Leg(it) }
        }
    }
}

@Composable
private fun Leg(leg: LegSelection) {
    val colors = SkypassTheme.colors
    val flight = leg.flight
    var drawn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { drawn = true }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FlapText(flight.originCode, tile = colors.boardRaised)
            DashedRoute(
                Modifier.weight(1f),
                color = colors.onBoard,
                dashColor = colors.onBoard2,
                progress = draw(drawn, 900),
                planeBackground = if (colors.isDark) colors.surface else colors.board,
            )
            FlapText(flight.destinationCode, tile = colors.boardRaised)
        }
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${flight.flightNumber} · ${flight.departure.format(LegDate)}", style = SkypassTheme.typography.bodySm, color = colors.onBoard2, maxLines = 1)
            Text(leg.seats.joinToString(", ") { it.code }, style = SkypassTheme.typography.bodySm, color = colors.onBoard2, maxLines = 1)
        }
    }
}

@Composable
private fun Wallet(uiState: PaymentUiState, onEvent: (PaymentEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val defaultTag = stringResource(R.string.payment_default)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.payment_method), style = SkypassTheme.typography.titleLg, color = colors.ink, modifier = Modifier.semantics { heading() })
        if (uiState.methods.isEmpty()) {
            Box(Modifier.fillMaxWidth().height(200.dp).shimmer().background(colors.surface, Shapes.hero))
        } else {
            WalletStack(
                cards = uiState.methods.map { it.toWalletCard(defaultTag) },
                selected = uiState.method?.key,
                onSelect = { key -> onEvent(PaymentEvent.SelectMethod(uiState.methods.indexOfFirst { it.key == key })) },
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(Shapes.button)
                .border(1.5.dp, colors.borderStrong, Shapes.button)
                .clickable(enabled = uiState.payState == PayState.Idle && !uiState.loading, role = Role.Button) { onEvent(PaymentEvent.AddCard) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        ) {
            Icon(SkypassIcons.Plus, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.payment_add_card), style = SkypassTheme.typography.label, color = colors.ink)
        }
    }
}

private val PaymentMethod.key: String get() = cardId ?: type.apiValue

private fun PaymentMethod.toWalletCard(defaultTag: String) = WalletCard(
    key = key,
    network = type,
    label = last4?.let { "$label $it" } ?: label,
    number = last4?.let(::maskedNumber).orEmpty(),
    holder = holder,
    expiry = expiry,
    tag = defaultTag.takeIf { isDefault },
)

/** The price as a ticket stub: the lines, the promo code, then the total under the tear. */
@Composable
private fun Receipt(uiState: PaymentUiState, onEvent: (PaymentEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val p = uiState.price
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.payment_summary), style = SkypassTheme.typography.titleLg, color = colors.ink, modifier = Modifier.semantics { heading() })
        Column(Modifier.fillMaxWidth().clip(Shapes.ticket).background(colors.surface)) {
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Line(pluralStringResource(R.plurals.payment_fare, uiState.passengers, uiState.passengers), money(p.fareUsd))
                Line(stringResource(R.string.payment_taxes), money(p.taxesUsd))
                Line(
                    stringResource(R.string.payment_seats, uiState.seats.joinToString(", ")),
                    if (p.seatFeesUsd == 0) stringResource(R.string.payment_included) else money(p.seatFeesUsd),
                )
                if (uiState.bags > 0) Line(pluralStringResource(R.plurals.payment_bags, uiState.bags, uiState.bags), money(p.bagsUsd))
                Promo(uiState, onEvent)
            }
            Perforation(notchColor = colors.bg, height = 22.dp, notchRadius = 9.dp)
            Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.payment_total), style = SkypassTheme.typography.titleSm, color = colors.ink, modifier = Modifier.weight(1f))
                    RollingText(money(p.totalUsd), style = SkypassTheme.typography.price, color = colors.ink)
                }
                // Shown in another currency: say what's actually charged.
                if (LocalCurrency.current != DisplayCurrency.USD) {
                    Text(
                        stringResource(R.string.payment_charged_usd, DisplayCurrency.USD.format(p.totalUsd)),
                        style = SkypassTheme.typography.caption,
                        color = colors.text2,
                    )
                }
            }
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = SkypassTheme.typography.body, color = SkypassTheme.colors.text2, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = SkypassTheme.typography.bodyStrong.copy(fontFeatureSettings = "tnum"), color = SkypassTheme.colors.ink)
    }
}

private enum class PromoSlot { Closed, Typing, Applied }

/** A quiet link until it's wanted, then a field, then the discount as a line of the receipt. */
@Composable
private fun Promo(uiState: PaymentUiState, onEvent: (PaymentEvent) -> Unit) {
    val colors = SkypassTheme.colors
    var open by rememberSaveable { mutableStateOf(false) }
    val slot = when {
        uiState.promo != null -> PromoSlot.Applied
        open || uiState.promoInput.isNotEmpty() -> PromoSlot.Typing
        else -> PromoSlot.Closed
    }
    // Kept for the fade out when the code is removed.
    val promo = remember { arrayOf(uiState.promo) }
    if (uiState.promo != null) promo[0] = uiState.promo
    Column {
        AnimatedContent(slot, transitionSpec = { fadeIn(tween(Motion.TAB)) togetherWith fadeOut(tween(Motion.TAB_EXIT)) }, label = "promo") { s ->
            when (s) {
                PromoSlot.Closed -> SkypassTextButton(
                    stringResource(R.string.payment_promo_add),
                    { open = true },
                    color = colors.brand,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                )
                PromoSlot.Typing -> {
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { if (open) focus.requestFocus() }
                    val label = stringResource(R.string.payment_promo)
                    Row(
                        Modifier.fillMaxWidth().height(48.dp).background(colors.surfaceSunken, Shapes.tile).padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (uiState.promoInput.isEmpty()) Text(label, style = SkypassTheme.typography.body, color = colors.text2)
                            BasicTextField(
                                value = uiState.promoInput,
                                onValueChange = { onEvent(PaymentEvent.PromoChanged(it)) },
                                singleLine = true,
                                textStyle = SkypassTheme.typography.label.copy(color = colors.ink, letterSpacing = 0.04.em),
                                cursorBrush = SolidColor(colors.brand),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { onEvent(PaymentEvent.ApplyPromo) }),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus).semantics { contentDescription = label },
                            )
                        }
                        if (uiState.promoChecking) {
                            Spinner(Modifier.padding(horizontal = 14.dp))
                        } else {
                            SkypassTextButton(stringResource(R.string.payment_apply), { onEvent(PaymentEvent.ApplyPromo) }, color = colors.brand)
                        }
                    }
                }
                PromoSlot.Applied -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.payment_promo_line, promo[0]?.code.orEmpty()), style = SkypassTheme.typography.bodyStrong, color = colors.brand)
                        Text(promo[0]?.description.orEmpty(), style = SkypassTheme.typography.caption, color = colors.text2, maxLines = 1)
                    }
                    IconCircleButton(
                        SkypassIcons.Close,
                        stringResource(R.string.payment_remove_promo),
                        { open = false; onEvent(PaymentEvent.RemovePromo) },
                        container = Color.Transparent,
                        tint = colors.text2,
                        iconSize = 16.dp,
                    )
                    Text("−" + money(uiState.price.discountUsd), style = SkypassTheme.typography.bodyStrong, color = colors.brand)
                }
            }
        }
        uiState.promoProblem?.let {
            Text(
                stringResource(if (it == PromoProblem.Invalid) R.string.payment_promo_invalid else R.string.payment_promo_network),
                style = SkypassTheme.typography.caption,
                color = if (colors.isDark) colors.alert else colors.danger,
                modifier = Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** What went wrong last time, if anything, and the runway. */
@Composable
private fun Footer(uiState: PaymentUiState, onEvent: (PaymentEvent) -> Unit) {
    val colors = SkypassTheme.colors
    val total = money(uiState.price.totalUsd)
    Column(
        Modifier.fillMaxWidth().background(colors.surface).navigationBarsPadding().padding(horizontal = 16.dp).padding(top = 14.dp, bottom = 12.dp),
    ) {
        // The text stays put while the banner closes.
        val shown = remember { arrayOf(uiState.payError) }
        if (uiState.payError != null) shown[0] = uiState.payError
        AnimatedVisibility(uiState.payError != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(
                Modifier
                    .padding(bottom = 12.dp)
                    .fillMaxWidth()
                    .clip(Shapes.tile)
                    .background(colors.peach)
                    .clickable { onEvent(PaymentEvent.DismissPayError) }
                    .padding(14.dp)
                    .semantics { liveRegion = LiveRegionMode.Assertive },
            ) { shown[0]?.let { Text(stringResource(it.text()), style = SkypassTheme.typography.bodySm, color = colors.danger) } }
        }
        SlideToConfirm(
            label = stringResource(R.string.payment_slide, total),
            description = stringResource(R.string.payment_pay, total),
            workingLabel = stringResource(R.string.payment_processing),
            doneLabel = stringResource(R.string.payment_paid),
            state = when (uiState.payState) {
                PayState.Idle -> SlideState.Ready
                PayState.Processing -> SlideState.Working
                PayState.Paid -> SlideState.Done
            },
            enabled = uiState.canPay,
            onConfirm = { onEvent(PaymentEvent.Pay) },
        )
    }
}

private fun BookingError.text(): Int = when (this) {
    BookingError.SeatTaken -> R.string.payment_error_seat
    BookingError.InvalidPromo -> R.string.payment_error_promo
    BookingError.CardDeclined -> R.string.payment_error_card
    BookingError.Network -> R.string.payment_error_network
    BookingError.Unknown -> R.string.payment_error_other
}
