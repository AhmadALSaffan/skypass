package com.skypass.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.skypass.core.designsystem.component.IconCircleButton
import com.skypass.core.designsystem.component.PrimaryButton
import com.skypass.core.designsystem.component.SkypassToggle
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.DarkStatusBar
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.domain.usecase.CardField
import com.skypass.core.domain.usecase.CardProblem
import com.skypass.core.domain.usecase.ValidateCardUseCase
import com.skypass.core.model.CardBrand
import com.skypass.core.model.CardDraft
import kotlinx.coroutines.launch
import java.time.Clock

/** The add-card form as a screen holds it. */
data class CardForm(
    val draft: CardDraft = CardDraft(),
    val problems: Map<CardField, CardProblem> = emptyMap(),
    val saving: Boolean = false,
    val failed: Boolean = false,
) {
    /** [changed] with the errors it fixed removed, and each field trimmed to what its brand allows. */
    fun edit(changed: CardDraft): CardForm {
        val brand = changed.brand
        val tidy = changed.copy(
            number = changed.digits.take(brand?.maxLength ?: MAX_DIGITS),
            expiry = changed.expiry.filter(Char::isDigit).take(4),
            cvc = changed.cvc.filter(Char::isDigit).take(brand?.cvcLength ?: 4),
            holder = changed.holder.take(MAX_HOLDER),
        )
        val stillWrong = problems.filterKeys { field -> field.valueIn(draft) == field.valueIn(tidy) }
        return copy(draft = tidy, problems = stillWrong, failed = false)
    }

    private fun CardField.valueIn(d: CardDraft): Any = when (this) {
        CardField.Number -> d.digits
        CardField.Expiry -> d.expiry
        CardField.Cvc -> d.cvc to d.brand
        CardField.Holder -> d.holder
    }

    private companion object {
        const val MAX_DIGITS = 19
        const val MAX_HOLDER = 80
    }
}

/** Shows the digits in the brand's groups: "4242 4242 4242 4242", or "3782 822463 10005" for Amex. */
private class CardNumberTransformation(private val brand: CardBrand?) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val groups = brand?.groups ?: listOf(4, 4, 4, 4, 3)
        // Where a space goes, counted in original characters.
        val breaks = groups.runningFold(0) { acc, g -> acc + g }.drop(1)
        val out = StringBuilder()
        text.text.forEachIndexed { i, c ->
            if (i > 0 && i in breaks) out.append(' ')
            out.append(c)
        }
        // A space sits before each break that has a digit after it; spaces[i] is its position in the shown text.
        val inserted = breaks.filter { it in 1 until text.length }
        val spaces = inserted.mapIndexed { i, b -> b + i }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset + inserted.count { it < offset }
            override fun transformedToOriginal(offset: Int) = (offset - spaces.count { it < offset }).coerceIn(0, text.length)
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}

/** "0828" shows as "08/28". */
private object ExpiryTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val t = text.text
        val shown = if (t.length > 2) t.take(2) + "/" + t.drop(2) else t
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = if (offset > 2) offset + 1 else offset
            override fun transformedToOriginal(offset: Int) = (if (offset > 2) offset - 1 else offset).coerceAtMost(t.length)
        }
        return TransformedText(AnnotatedString(shown), mapping)
    }
}

@Composable
fun cardProblemText(field: CardField, problem: CardProblem, brand: CardBrand?): String = when (problem) {
    CardProblem.Required -> stringResource(R.string.card_problem_required)
    CardProblem.Unsupported -> stringResource(R.string.card_problem_unsupported)
    CardProblem.Expired -> stringResource(R.string.card_problem_expired)
    CardProblem.Invalid -> when (field) {
        CardField.Number -> stringResource(R.string.card_problem_number)
        CardField.Expiry -> stringResource(R.string.card_problem_expiry)
        CardField.Cvc -> stringResource(R.string.card_problem_cvc, brand?.cvcLength ?: 3)
        CardField.Holder -> stringResource(R.string.card_problem_holder)
    }
}

/** The order the card asks for things; the ordinal is the step. */
private val Steps = listOf(CardField.Number, CardField.Expiry, CardField.Cvc, CardField.Holder)

/**
 * "Add a card", one question at a time under a card that fills in as you answer: it takes its
 * network's colour from the first digits, turns over for the security code, and moves on by itself
 * when an answer is complete. Covers the whole screen while [form] isn't null.
 *
 * Only the last four digits, the expiry and the name are ever saved. The screen's own view model
 * checks everything again when saving; if it objects, the page goes back to that question.
 */
@Composable
fun AddCardFlow(
    form: CardForm?,
    onChange: (CardForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    saveLabel: String = stringResource(R.string.card_save),
) {
    // What was showing stays on the page while it slides away.
    var last by remember { mutableStateOf(form) }
    if (form != null) last = form
    AnimatedVisibility(
        visible = form != null,
        enter = slideInVertically(tween(Motion.ENTER, easing = Motion.EmphasizedDecelerate)) { it / 3 } + fadeIn(tween(Motion.TAB)),
        exit = slideOutVertically(tween(Motion.SCREEN, easing = Motion.Emphasized)) { it / 2 } + fadeOut(tween(Motion.TAB)),
    ) {
        last?.let { AddCardPage(it, open = form != null, onChange, onSave, onDismiss, saveLabel) }
    }
}

@Composable
private fun AddCardPage(
    form: CardForm,
    open: Boolean,
    onChange: (CardForm) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    saveLabel: String,
) {
    val colors = SkypassTheme.colors
    val haptics = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val validate = remember { ValidateCardUseCase(Clock.systemDefaultZone()) }
    var step by rememberSaveable { mutableStateOf(0) }
    val field = Steps[step]
    val shake = remember { Animatable(0f) }

    fun refuse() {
        haptics.performHapticFeedback(HapticFeedbackType.Reject)
        scope.launch {
            shake.snapTo(0f)
            shake.animateTo(0f, keyframes { durationMillis = 320; -9f at 50; 8f at 110; -6f at 170; 4f at 230 })
        }
    }

    /** Moves on if [draft] answers this question, or says what's wrong with it. */
    fun next(draft: CardDraft, base: CardForm = form) {
        val problem = validate(draft)[field]
        if (problem != null) {
            onChange(base.copy(problems = base.problems + (field to problem)))
            refuse()
        } else if (step < Steps.lastIndex) {
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            step++
        } else {
            focus.clearFocus()
            onSave()
        }
    }

    fun type(draft: CardDraft) {
        val edited = form.edit(draft)
        val grew = field.valueIn(edited.draft).length > field.valueIn(form.draft).length
        onChange(edited)
        if (grew && edited.draft.completes(field)) next(edited.draft, edited)
    }

    fun back() {
        if (form.saving) return
        if (step > 0) step-- else {
            focus.clearFocus()
            onDismiss()
        }
    }

    // Saving found something: go to the first question that needs another look.
    LaunchedEffect(form.problems) {
        val wrong = Steps.indexOfFirst { it in form.problems }
        if (wrong >= 0 && field !in form.problems) step = wrong
    }
    BackHandler(enabled = open) { back() }
    if (open) DarkStatusBar(true)

    Column(
        Modifier
            .fillMaxSize()
            .background(if (colors.isDark) colors.bg else colors.board)
            // The page underneath mustn't feel these touches.
            .pointerInput(Unit) { }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            IconCircleButton(
                if (step == 0) SkypassIcons.Close else SkypassIcons.ArrowLeft,
                stringResource(if (step == 0) R.string.card_close else R.string.card_previous),
                ::back,
                container = colors.boardRaised,
                tint = colors.onBoard,
            )
            StepBar(step, Modifier.weight(1f))
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            // The card gives way to the keyboard rather than pushing the question off the page.
            val full = minOf(maxWidth, 420.dp)
            val cardHeight = (maxHeight - QuestionHeight).coerceIn(110.dp, full / CARD_RATIO)
            val scale = cardHeight / (full / CARD_RATIO)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.padding(top = 10.dp).height(cardHeight), contentAlignment = Alignment.TopCenter) {
                    LiveCard(
                        form.draft,
                        field,
                        Modifier
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .widthIn(max = full)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                            },
                    )
                }
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val way = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { way * it / 4 } + fadeIn(tween(Motion.TAB))) togetherWith
                            (slideOutHorizontally(tween(Motion.EXIT)) { -way * it / 6 } + fadeOut(tween(Motion.TAB_EXIT)))
                    },
                    label = "question",
                    modifier = Modifier.padding(top = 22.dp).graphicsLayer { translationX = shake.value.dp.toPx() },
                ) { shown ->
                    Question(form, Steps[shown], current = shown == step && open, onType = ::type, onDone = { next(form.draft) })
                }
            }
        }
        if (form.failed) {
            Text(
                stringResource(R.string.card_save_failed),
                style = SkypassTheme.typography.bodySm,
                color = colors.accent,
                modifier = Modifier.padding(bottom = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        PrimaryButton(
            if (step == Steps.lastIndex) saveLabel else stringResource(R.string.card_next),
            onClick = { next(form.draft) },
            loading = form.saving,
            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
        )
    }
}

/** Room under the card for the question, its answer and the line below. */
private val QuestionHeight = 196.dp

/** Four bars; the current one fills as you arrive on it. */
@Composable
private fun StepBar(step: Int, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val description = stringResource(R.string.card_step, step + 1, Steps.size)
    Row(modifier.semantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Steps.indices.forEach { i ->
            val filled by animateFloatAsState(if (i <= step) 1f else 0f, tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate), label = "step")
            Box(Modifier.weight(1f).height(5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(colors.boardRaised)) {
                Box(Modifier.fillMaxWidth(filled).height(5.dp).background(colors.accent))
            }
        }
    }
}

@Composable
private fun Question(form: CardForm, field: CardField, current: Boolean, onType: (CardDraft) -> Unit, onDone: () -> Unit) {
    val colors = SkypassTheme.colors
    val draft = form.draft
    val brand = draft.brand
    val requester = remember { FocusRequester() }
    LaunchedEffect(current) { if (current) requester.requestFocus() }
    val problem = form.problems[field]?.let { cardProblemText(field, it, brand) }
    val question = stringResource(
        when (field) {
            CardField.Number -> R.string.card_number
            CardField.Expiry -> R.string.card_ask_expiry
            CardField.Cvc -> R.string.card_cvc
            CardField.Holder -> R.string.card_holder
        },
    )
    val value = field.valueIn(draft)
    val line by animateColorAsState(if (problem != null) colors.alert else colors.accent, tween(Motion.TAB), label = "line")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(question, style = SkypassTheme.typography.titleSm, color = colors.onBoard2, modifier = Modifier.semantics { heading() })
        Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
            val style = SkypassTheme.typography.price.copy(fontFeatureSettings = "tnum")
            if (value.isEmpty()) {
                Text(
                    when (field) {
                        CardField.Number -> "1234 5678 9012 3456"
                        CardField.Expiry -> "MM/YY"
                        CardField.Cvc -> if (brand == CardBrand.Amex) "1234" else "123"
                        CardField.Holder -> stringResource(R.string.card_holder_hint)
                    },
                    style = if (field == CardField.Holder) SkypassTheme.typography.titleLg else style.copy(fontSize = SkypassTheme.typography.figureSm.fontSize),
                    color = colors.onBoard2.copy(alpha = 0.5f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = {
                    onType(
                        when (field) {
                            CardField.Number -> draft.copy(number = it)
                            CardField.Expiry -> draft.copy(expiry = it)
                            CardField.Cvc -> draft.copy(cvc = it)
                            CardField.Holder -> draft.copy(holder = it)
                        },
                    )
                },
                enabled = !form.saving,
                singleLine = true,
                textStyle = (if (field == CardField.Number || field == CardField.Holder) SkypassTheme.typography.figureSm.copy(fontFeatureSettings = "tnum") else style)
                    .copy(color = colors.onBoard),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = if (field == CardField.Holder) KeyboardCapitalization.Characters else KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    keyboardType = when (field) {
                        CardField.Holder -> KeyboardType.Text
                        CardField.Cvc -> KeyboardType.NumberPassword
                        else -> KeyboardType.Number
                    },
                    imeAction = if (field == CardField.Holder) ImeAction.Done else ImeAction.Next,
                ),
                keyboardActions = KeyboardActions(onAny = { onDone() }),
                visualTransformation = when (field) {
                    CardField.Number -> CardNumberTransformation(brand)
                    CardField.Expiry -> ExpiryTransformation
                    CardField.Cvc -> PasswordVisualTransformation()
                    CardField.Holder -> VisualTransformation.None
                },
                modifier = Modifier.fillMaxWidth().focusRequester(requester).semantics {
                    contentDescription = question
                    if (problem != null) error(problem)
                },
            )
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(line))
        Text(
            problem ?: stringResource(
                when (field) {
                    CardField.Number -> R.string.card_hint_number
                    CardField.Expiry -> R.string.card_hint_expiry
                    CardField.Cvc -> if (brand == CardBrand.Amex) R.string.card_hint_cvc_amex else R.string.card_hint_cvc
                    CardField.Holder -> R.string.card_hint_holder
                },
            ),
            style = SkypassTheme.typography.bodySm,
            color = if (problem != null) colors.accent else colors.onBoard2,
        )
        if (field == CardField.Holder) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(draft.makeDefault, enabled = !form.saving, role = Role.Switch) { onType(draft.copy(makeDefault = it)) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.card_default), style = SkypassTheme.typography.label, color = colors.onBoard, modifier = Modifier.weight(1f))
                SkypassToggle(checked = draft.makeDefault, onCheckedChange = null)
            }
        }
    }
}

/** The card as answered so far. It turns over while the security code is asked for. */
@Composable
private fun LiveCard(draft: CardDraft, field: CardField, modifier: Modifier = Modifier) {
    val brand = draft.brand
    val turn by animateFloatAsState(
        if (field == CardField.Cvc) 180f else 0f,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow),
        label = "turn",
    )
    val showBack = turn > 90f
    Box(
        modifier.graphicsLayer {
            rotationY = turn
            cameraDistance = 14 * density
        },
    ) {
        if (showBack) {
            CardBack(brand?.paymentType, draft.cvc, brand?.cvcLength ?: 3, Modifier.graphicsLayer { rotationY = 180f })
        } else {
            CardFront(
                network = brand?.paymentType,
                label = brand?.label ?: stringResource(R.string.card_new),
                number = draft.shownNumber(),
                holder = draft.holder.ifBlank { stringResource(R.string.card_holder_placeholder) },
                expiry = draft.expiry.padEnd(4, '•').let { it.take(2) + "/" + it.drop(2) },
                active = field,
            )
        }
    }
}

/** "4242 42•• •••• ••••": the digits so far in the brand's groups, dots for the rest. */
private fun CardDraft.shownNumber(): String {
    val length = maxOf(digits.length, if (brand == CardBrand.Amex) 15 else 16)
    val padded = digits.padEnd(length, '•')
    var from = 0
    return (brand?.groups ?: listOf(4, 4, 4, 4, 3)).mapNotNull { size ->
        padded.drop(from).take(size).takeIf { it.isNotEmpty() }.also { from += size }
    }.joinToString(" ")
}

private fun CardField.valueIn(draft: CardDraft): String = when (this) {
    CardField.Number -> draft.digits
    CardField.Expiry -> draft.expiry
    CardField.Cvc -> draft.cvc
    CardField.Holder -> draft.holder
}

/** Enough typed to move on without pressing Next. A name can always be longer. */
private fun CardDraft.completes(field: CardField): Boolean = when (field) {
    CardField.Number -> digits.length == if (brand == CardBrand.Amex) 15 else 16
    CardField.Expiry -> expiry.length == 4
    CardField.Cvc -> cvc.length == (brand?.cvcLength ?: 3)
    CardField.Holder -> false
}
