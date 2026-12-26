package com.skypass.feature.profile

import com.skypass.core.designsystem.theme.shimmer
import com.skypass.core.designsystem.theme.reveal
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skypass.core.designsystem.component.PaymentLogo
import com.skypass.core.designsystem.component.PolicyNote
import com.skypass.core.designsystem.component.PrimaryButton
import com.skypass.core.designsystem.component.SkypassTextButton
import com.skypass.core.designsystem.component.SkypassTopBar
import com.skypass.core.designsystem.component.StatusPill
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.model.PaymentMethodType
import com.skypass.core.model.SavedCard
import com.skypass.core.ui.AddCardFlow
import com.skypass.core.ui.CARD_RATIO
import com.skypass.core.ui.WalletCard
import com.skypass.core.ui.WalletStack
import com.skypass.core.ui.maskedNumber

@Composable
fun PaymentMethodsRoute(onBack: () -> Unit, viewModel: PaymentMethodsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PaymentMethodsScreen(state, viewModel::onEvent, onBack)
}

@Composable
fun PaymentMethodsScreen(state: PaymentMethodsUiState, onEvent: (PaymentMethodsEvent) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    // The card in front; whatever was just added or made default comes forward.
    var front by rememberSaveable { mutableStateOf<String?>(null) }
    val known = remember { mutableSetOf<String>() }
    LaunchedEffect(state.cards) {
        val added = state.cards.firstOrNull { it.id !in known }
        if (known.isNotEmpty() && added != null) front = added.id
        known.clear()
        known += state.cards.map { it.id }
    }
    Box(modifier.fillMaxSize().background(colors.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            SkypassTopBar(stringResource(R.string.profile_payments), onBack = onBack, subtitle = stringResource(R.string.profile_payments_subtitle))
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.changeFailed) Text(stringResource(R.string.profile_change_failed), style = SkypassTheme.typography.bodySm, color = if (colors.isDark) colors.alert else colors.danger)
                when {
                    state.loading -> Box(Modifier.fillMaxWidth().aspectRatio(CARD_RATIO).shimmer().background(colors.surface, Shapes.hero))
                    state.error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.profile_offline), style = SkypassTheme.typography.bodySm, color = colors.text2, modifier = Modifier.weight(1f))
                        SkypassTextButton(stringResource(R.string.profile_retry), { onEvent(PaymentMethodsEvent.Retry) }, color = colors.brand)
                    }
                    state.cards.isEmpty() -> EmptyWallet()
                    else -> {
                        val shown = state.cards.firstOrNull { it.id == front } ?: state.cards.first()
                        val expiredTag = stringResource(R.string.profile_card_expired_tag)
                        val defaultTag = stringResource(R.string.profile_card_default)
                        WalletStack(
                            cards = state.cards.map { card ->
                                val expired = card.isExpired(state.today)
                                WalletCard(
                                    key = card.id,
                                    network = card.brand.paymentType,
                                    label = "${card.brand.label} ${card.last4}",
                                    number = maskedNumber(card.last4),
                                    holder = card.holder,
                                    expiry = card.expiry,
                                    tag = if (expired) expiredTag else defaultTag.takeIf { card.isDefault },
                                    dimmed = expired,
                                )
                            },
                            selected = shown.id,
                            onSelect = { front = it; onEvent(PaymentMethodsEvent.CancelDelete) },
                            modifier = Modifier.reveal(0),
                        )
                        CardActions(shown, expired = shown.isExpired(state.today), confirming = state.confirmingDelete == shown.id, onEvent = onEvent)
                    }
                }
                PrimaryButton(
                    stringResource(R.string.profile_add_card),
                    onClick = { onEvent(PaymentMethodsEvent.AddCard) },
                    leadingIcon = SkypassIcons.Plus,
                    modifier = Modifier.fillMaxWidth().reveal(1),
                )
                Row(
                    Modifier.fillMaxWidth().reveal(2).clip(Shapes.card).background(colors.surface).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    PaymentLogo(PaymentMethodType.GooglePay, width = 64.dp, height = 38.dp)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.profile_pay_google), style = SkypassTheme.typography.label, color = colors.ink)
                        Text(stringResource(R.string.profile_pay_google_detail), style = SkypassTheme.typography.caption, color = colors.text2)
                    }
                    StatusPill(stringResource(R.string.profile_pay_ready))
                }
                Column(Modifier.reveal(3), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PolicyNote(stringResource(R.string.profile_pay_not_stored), positive = true)
                    PolicyNote(stringResource(R.string.profile_pay_stays), positive = false)
                }
            }
        }
        AddCardFlow(
            form = state.cardForm,
            onChange = { onEvent(PaymentMethodsEvent.UpdateCard(it)) },
            onSave = { onEvent(PaymentMethodsEvent.SaveCard) },
            onDismiss = { onEvent(PaymentMethodsEvent.DismissAddCard) },
        )
    }
}

/** An empty card-shaped slot, waiting. */
@Composable
private fun EmptyWallet() {
    val colors = SkypassTheme.colors
    Box(
        Modifier.fillMaxWidth().aspectRatio(CARD_RATIO).drawBehind {
            drawRoundRect(
                colors.borderStrong,
                cornerRadius = CornerRadius(20.dp.toPx()),
                style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 7.dp.toPx()))),
            )
        }.padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.profile_no_cards), style = SkypassTheme.typography.body, color = colors.text2, textAlign = TextAlign.Center)
    }
}

/** What can be done with the card in front. */
@Composable
private fun CardActions(card: SavedCard, expired: Boolean, confirming: Boolean, onEvent: (PaymentMethodsEvent) -> Unit) {
    val colors = SkypassTheme.colors
    val danger = if (colors.isDark) colors.alert else colors.danger
    AnimatedContent(
        targetState = confirming,
        transitionSpec = { fadeIn(tween(Motion.SCREEN)) togetherWith fadeOut(tween(Motion.EXIT)) },
        label = "cardActions",
    ) { asking ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (asking) {
                Text(stringResource(R.string.profile_remove_card_q), style = SkypassTheme.typography.bodySm, color = colors.ink, modifier = Modifier.weight(1f))
                SkypassTextButton(stringResource(R.string.profile_keep), { onEvent(PaymentMethodsEvent.CancelDelete) })
                SkypassTextButton(stringResource(R.string.profile_remove), { onEvent(PaymentMethodsEvent.ConfirmDelete) }, color = danger)
            } else {
                if (!card.isDefault && !expired) {
                    SkypassTextButton(stringResource(R.string.profile_make_default), { onEvent(PaymentMethodsEvent.MakeDefault(card)) }, color = colors.brand)
                }
                Spacer(Modifier.weight(1f))
                SkypassTextButton(stringResource(R.string.profile_remove), { onEvent(PaymentMethodsEvent.AskDelete(card.id)) }, color = danger)
            }
        }
    }
}
