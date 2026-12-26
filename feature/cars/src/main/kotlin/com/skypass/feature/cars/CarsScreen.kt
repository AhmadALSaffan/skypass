package com.skypass.feature.cars

import com.skypass.core.designsystem.component.BoardPanel
import com.skypass.core.designsystem.component.BoardTopBar
import androidx.compose.ui.platform.LocalDensity
import com.skypass.core.designsystem.component.FlapText
import com.skypass.core.designsystem.component.RollingText
import com.skypass.core.designsystem.component.panel
import com.skypass.core.designsystem.theme.Motion
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import com.skypass.core.designsystem.theme.shimmer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skypass.core.designsystem.component.Eyebrow
import com.skypass.core.designsystem.component.FilterChip
import com.skypass.core.designsystem.component.PrimaryButton
import com.skypass.core.designsystem.component.SkypassTextButton
import com.skypass.core.designsystem.component.SkypassToggle
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.component.carImageRes
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.designsystem.theme.pressScale
import com.skypass.core.designsystem.theme.reveal
import com.skypass.core.domain.usecase.RentalProblem
import com.skypass.core.model.Car
import com.skypass.core.model.CarType
import com.skypass.core.model.Rental
import com.skypass.core.model.ReservationError
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** In the traveller's currency (Settings), from US dollars. */
@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
internal fun usd(amount: Int): String = com.skypass.core.designsystem.theme.money(amount)

private val WhenFormat = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale.getDefault())

/** "Fri 20 Nov · 14:00", as on the board. */
internal fun LocalDateTime.rentalLabel(): String = format(WhenFormat)

@Composable
fun CarsRoute(onBack: () -> Unit, onOpenMyTrips: () -> Unit, viewModel: CarsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val openTrips by rememberUpdatedState(onOpenMyTrips)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                CarsEffect.OpenMyTrips -> openTrips()
            }
        }
    }
    CarsScreen(state, viewModel::onEvent, onBack)
}

@Composable
fun CarsScreen(state: CarsUiState, onEvent: (CarsEvent) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(modifier.fillMaxSize().background(colors.bg)) {
        BoardTopBar(stringResource(R.string.cars_title), onBack = onBack)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Always present (even before the rental resolves) so the list never opens scrolled.
            item(key = "trip") {
                TripBoard(state.rental, state.problem, onEvent)
            }
            item(key = "types") { TypeChips(state.type, onEvent, Modifier.reveal(1)) }
            when {
                state.error != null -> item(key = "error") { Box(Modifier.padding(horizontal = 20.dp)) { OfflineCard(onRetry = { onEvent(CarsEvent.Retry) }) } }
                state.loading -> item(key = "skeleton") { SkeletonStage() }
                state.isEmpty -> item(key = "empty") {
                    Text(
                        stringResource(R.string.cars_empty),
                        style = SkypassTheme.typography.bodySm,
                        color = colors.text2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp).animateItem(),
                    )
                }
                else -> item(key = "stage") {
                    Showroom(state.cars, state.selected, state.type, onSelect = { onEvent(CarsEvent.SelectCar(it)) }, modifier = Modifier.reveal(2))
                }
            }
        }
        Footer(state, onEvent)
    }

    state.picker?.let { PlacePickerSheet(it, state.rental, onEvent) }
    if (state.pickingDates) state.rental?.let { RentalDatesDialog(it, state.firstBookableDate, onEvent) }
    state.checkout?.let { sheet ->
        val car = state.selected
        val rental = state.rental
        if (car != null && rental != null) CheckoutSheet(sheet, car, rental, state, onEvent)
    }
    (state.reserve as? CarReserveState.Reserved)?.let { ReservedSheet(it, state.rental, onEvent) }
}

// ---------------------------------------------------------------------------------------------
// The trip, on a board
// ---------------------------------------------------------------------------------------------

@Composable
private fun TripBoard(rental: Rental?, problem: RentalProblem?, onEvent: (CarsEvent) -> Unit) {
    val colors = SkypassTheme.colors
    BoardPanel {
        if (rental == null) {
            Box(Modifier.fillMaxWidth().height(196.dp).shimmer().background(colors.boardRaised, Shapes.card))
            return@BoardPanel
        }
        Column(Modifier.reveal(0).clip(Shapes.card).background(colors.boardRaised)) {
            PlaceRow(stringResource(R.string.cars_pickup), rental.pickup.label, rental.pickup.airportCode) { onEvent(CarsEvent.PickPickup) }
            HorizontalDivider(color = colors.panel, thickness = 2.dp)
            PlaceRow(
                stringResource(R.string.cars_dropoff),
                if (rental.sameReturn) stringResource(R.string.cars_same_as_pickup) else rental.dropoff.label,
                rental.dropoff.airportCode,
            ) { onEvent(CarsEvent.PickDropoff) }
        }
        Row(
            Modifier
                .reveal(1)
                .fillMaxWidth()
                .clip(Shapes.xs)
                .clickable(role = Role.Button) { onEvent(CarsEvent.PickDates) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WhenCell(stringResource(R.string.cars_from), rental.pickupAt, Alignment.Start, Modifier.weight(1f))
            Text(
                pluralStringResource(R.plurals.cars_day_count, rental.days, rental.days),
                style = SkypassTheme.typography.labelSm,
                color = colors.onAccent,
                modifier = Modifier.background(colors.accent, Shapes.pill).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            WhenCell(stringResource(R.string.cars_until), rental.dropoffAt, Alignment.End, Modifier.weight(1f))
        }
        AnimatedVisibility(problem != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Text(
                stringResource(
                    when (problem) {
                        RentalProblem.PickupInPast -> R.string.cars_problem_past
                        RentalProblem.DropoffBeforePickup -> R.string.cars_problem_order
                        else -> R.string.cars_problem_long
                    },
                ),
                style = SkypassTheme.typography.labelSm,
                color = colors.accent,
            )
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.cars_same_return),
                style = SkypassTheme.typography.labelMd,
                color = colors.onBoard,
                modifier = Modifier.weight(1f),
            )
            SkypassToggle(rental.sameReturn, onCheckedChange = { onEvent(CarsEvent.SetSameReturn(it)) })
        }
    }
}

@Composable
private fun PlaceRow(label: String, value: String, code: String?, onClick: () -> Unit) {
    val colors = SkypassTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (code != null) FlapText(code, style = SkypassTheme.typography.figureSm, tile = colors.panel)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Eyebrow(label, color = colors.onBoard2)
            Text(value, style = SkypassTheme.typography.label, color = colors.onBoard, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(SkypassIcons.ChevronRight, contentDescription = null, tint = colors.onBoard2, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun WhenCell(label: String, at: LocalDateTime, align: Alignment.Horizontal, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Eyebrow(label, color = colors.onBoard2)
        RollingText(at.format(DayFormat), style = SkypassTheme.typography.figureSm, color = colors.onBoard)
        Text(at.format(HourFormat), style = SkypassTheme.typography.caption, color = colors.onBoard2)
    }
}

private val DayFormat = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val HourFormat = DateTimeFormatter.ofPattern("EEEE, HH:mm", Locale.getDefault())

@Composable
private fun TypeChips(selected: CarType, onEvent: (CarsEvent) -> Unit, modifier: Modifier = Modifier) {
    // Scrolls rather than sharing the width, so large text never breaks a word.
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CarType.entries.forEach { type ->
            FilterChip(type.label, selected = type == selected, onClick = { onEvent(CarsEvent.SelectType(type)) })
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The showroom: one parking bay, and the cars drive through it
// ---------------------------------------------------------------------------------------------

@Composable
private fun Showroom(cars: List<Car>, selected: Car?, type: CarType, onSelect: (Car) -> Unit, modifier: Modifier = Modifier) {
    // A new type is a new row of cars, so its pager starts again.
    key(type, cars.size) {
        val start = cars.indexOfFirst { it.id == selected?.id }.coerceAtLeast(0)
        val pager = rememberPagerState(start) { cars.size }
        val scope = rememberCoroutineScope()
        val pick by rememberUpdatedState(onSelect)
        LaunchedEffect(pager, cars) {
            snapshotFlow { pager.settledPage }.distinctUntilChanged().drop(1).collect { page -> cars.getOrNull(page)?.let(pick) }
        }
        val shown = cars[pager.currentPage.coerceIn(cars.indices)]
        Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Stage(cars, pager, type)
            AnimatedContent(
                targetState = shown,
                transitionSpec = {
                    (slideInVertically(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { it / 6 } + fadeIn(tween(Motion.TAB))) togetherWith
                        fadeOut(tween(Motion.TAB_EXIT))
                },
                contentKey = { it.id },
                label = "carFacts",
            ) { CarFacts(it) }
            if (cars.size > 1) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cars.forEachIndexed { index, car ->
                        CarTab(car, index == pager.currentPage, Modifier.weight(1f)) { scope.launch { pager.animateScrollToPage(index) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Stage(cars: List<Car>, pager: PagerState, type: CarType) {
    val shown = cars[pager.currentPage.coerceIn(cars.indices)]
    val wall by animateColorAsState(Color(shown.stageColor), tween(420), label = "wall")
    val arrive = remember { Animatable(1f) }
    LaunchedEffect(Unit) { arrive.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 90f)) }
    val word = type.label.uppercase()
    Box(Modifier.fillMaxWidth().height(236.dp).clip(Shapes.hero).background(wall)) {
        // The type, painted on the wall behind the car.
        Box(Modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.TopCenter) {
            Text(
                word,
                style = SkypassTheme.typography.codeXl.copy(fontSize = with(LocalDensity.current) { 56.dp.toSp() }),
                color = Color(0xFF101114).copy(alpha = 0.1f),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.clearAndSetSemantics { },
            )
        }
        Canvas(Modifier.matchParentSize()) {
            val horizon = size.height * 0.66f
            drawRect(Color(0xFF26282E), Offset(0f, horizon), Size(size.width, size.height - horizon))
            // Bay lines run to one point far behind the wall. The floor slides a little with the cars.
            val vanish = Offset(size.width / 2, -size.height * 0.5f)
            val drift = -(pager.currentPage + pager.currentPageOffsetFraction) * size.width * 0.62f
            clipRect(top = horizon) {
                for (bay in -3..6) {
                    val foot = size.width * (0.04f + 0.92f * bay) + drift * 1.48f
                    val half = 5.dp.toPx()
                    drawPath(
                        Path().apply {
                            moveTo(foot - half, size.height)
                            lineTo(foot + half, size.height)
                            val t = (size.height - horizon) / (size.height - vanish.y)
                            lineTo(foot + half + (vanish.x - foot - half) * t, horizon)
                            lineTo(foot - half + (vanish.x - foot + half) * t, horizon)
                            close()
                        },
                        Color(0xFFFFC800),
                    )
                }
            }
        }
        HorizontalPager(pager, Modifier.matchParentSize(), beyondViewportPageCount = 1) { page ->
            val car = cars[page]
            Box(
                Modifier.fillMaxSize().semantics { contentDescription = car.name },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.94f)
                        .padding(bottom = 22.dp)
                        .graphicsLayer {
                            val away = (pager.currentPage - page) + pager.currentPageOffsetFraction
                            // It rolls in from the right, and leans back as it moves off.
                            translationX = size.width * 0.9f * arrive.value - size.width * 0.18f * away
                            rotationZ = (away * 3f).coerceIn(-3f, 3f)
                        },
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Canvas(Modifier.fillMaxWidth(0.9f).height(22.dp).graphicsLayer { translationY = 8.dp.toPx() }) {
                        scale(scaleX = size.width / size.height, scaleY = 1f) {
                            drawCircle(
                                brush = Brush.radialGradient(0f to Color(0xB3000000), 1f to Color.Transparent, center = center, radius = size.height / 2),
                                radius = size.height / 2,
                            )
                        }
                    }
                    Image(
                        painter = painterResource(carImageRes(car.imagePath)),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.BottomCenter,
                        modifier = Modifier.fillMaxWidth().height(158.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CarFacts(car: Car) {
    val colors = SkypassTheme.colors
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(car.name, style = SkypassTheme.typography.figure, color = colors.ink)
                Text(stringResource(R.string.cars_or_similar, car.supplier), style = SkypassTheme.typography.bodySm, color = colors.text2)
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(usd(car.pricePerDayUsd), style = SkypassTheme.typography.figure, color = colors.ink)
                Text(stringResource(R.string.cars_per_day), style = SkypassTheme.typography.caption, color = colors.text2, modifier = Modifier.padding(bottom = 3.dp))
            }
        }
        Row(Modifier.fillMaxWidth().clip(Shapes.card).background(colors.surface).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Fact(car.seats.toString(), stringResource(R.string.cars_fact_seats), Modifier.weight(1f))
            Fact(car.bags.toString(), stringResource(R.string.cars_fact_bags), Modifier.weight(1f))
            Fact(car.transmission, stringResource(R.string.cars_fact_gears), Modifier.weight(1f))
        }
        if (car.freeCancellation) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(SkypassIcons.Check, contentDescription = null, tint = colors.brand, modifier = Modifier.size(14.dp))
                Text(stringResource(R.string.cars_free_cancel), style = SkypassTheme.typography.labelSm, color = colors.brand)
            }
        }
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(modifier.semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = SkypassTheme.typography.titleLg, color = colors.ink, maxLines = 1)
        Text(label, style = SkypassTheme.typography.caption, color = colors.text2, maxLines = 1)
    }
}

/** A thumbnail that brings its car into the bay. */
@Composable
private fun CarTab(car: Car, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val border by animateColorAsState(if (selected) colors.ink else colors.surface, tween(200), label = "carBorder")
    Row(
        modifier
            .pressScale(interaction, 0.96f)
            .clip(Shapes.card)
            .background(colors.surface)
            .border(2.dp, border, Shapes.card)
            .selectable(selected, interaction, indication = null, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(painterResource(carImageRes(car.imagePath)), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.size(56.dp, 36.dp))
        Column(Modifier.weight(1f)) {
            Text(car.name, style = SkypassTheme.typography.labelSm, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(usd(car.pricePerDayUsd) + " " + stringResource(R.string.cars_per_day), style = SkypassTheme.typography.caption, color = colors.text2, maxLines = 1)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sticky footer
// ---------------------------------------------------------------------------------------------

@Composable
private fun Footer(state: CarsUiState, onEvent: (CarsEvent) -> Unit) {
    val colors = SkypassTheme.colors
    val car = state.selected
    val price = state.price
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = colors.border)
        state.reserveError?.takeIf { state.checkout == null }?.let { error ->
            Text(
                stringResource(
                    when (error) {
                        ReservationError.InvalidDates -> R.string.cars_error_dates
                        ReservationError.Network -> R.string.cars_error_network
                        else -> R.string.cars_error_unknown
                    },
                ),
                style = SkypassTheme.typography.caption,
                color = colors.danger,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp).clickable { onEvent(CarsEvent.DismissReserveError) },
            )
        }
        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.width(150.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (car != null && price != null) {
                    Text(
                        pluralStringResource(R.plurals.cars_days, price.days, car.name, price.days),
                        style = SkypassTheme.typography.caption,
                        color = colors.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    RollingText(usd(price.totalUsd), style = SkypassTheme.typography.figure, color = colors.ink)
                    if (price.oneWayFeeUsd > 0) {
                        Text(stringResource(R.string.cars_one_way_fee, usd(price.oneWayFeeUsd)), style = SkypassTheme.typography.caption, color = colors.text2)
                    }
                }
            }
            PrimaryButton(
                text = stringResource(R.string.cars_reserve),
                onClick = { onEvent(CarsEvent.Reserve) },
                enabled = state.canReserve,
                height = 54.dp,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// States
// ---------------------------------------------------------------------------------------------

@Composable
private fun SkeletonStage() {
    val colors = SkypassTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).shimmer(0), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().height(236.dp).background(colors.border, Shapes.hero))
        Box(Modifier.width(180.dp).height(20.dp).background(colors.border, Shapes.xs))
        Box(Modifier.fillMaxWidth().height(70.dp).background(colors.borderSoft, Shapes.card))
    }
}

@Composable
private fun OfflineCard(onRetry: () -> Unit) {
    val colors = SkypassTheme.colors
    Column(
        Modifier.fillMaxWidth().background(colors.surface, Shapes.heroLg).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(SkypassIcons.CloudOff, contentDescription = null, tint = colors.text2, modifier = Modifier.size(28.dp))
        Text(stringResource(R.string.cars_offline_title), style = SkypassTheme.typography.label, color = colors.ink)
        Text(stringResource(R.string.cars_offline_body), style = SkypassTheme.typography.bodySm, color = colors.text2, textAlign = TextAlign.Center)
        SkypassTextButton(stringResource(R.string.cars_retry), onRetry, color = colors.brand)
    }
}
