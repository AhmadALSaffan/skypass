package com.skypass.feature.explore

import com.skypass.core.designsystem.component.BoardPanel
import com.skypass.core.designsystem.component.DashedRoute
import com.skypass.core.designsystem.component.FlapText
import com.skypass.core.designsystem.component.PhotoTag
import com.skypass.core.designsystem.component.panel
import com.skypass.core.designsystem.component.photoScrim
import com.skypass.core.designsystem.component.scrollParallax
import com.skypass.core.designsystem.theme.DarkStatusBar
import com.skypass.core.designsystem.theme.draw
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import com.skypass.core.designsystem.theme.LocalBottomBarInset
import com.skypass.core.designsystem.theme.photoSettle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.skypass.core.designsystem.theme.shimmer
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.skypass.core.designsystem.component.AnzKoru
import com.skypass.core.designsystem.component.AnzWordmark
import com.skypass.core.designsystem.component.Eyebrow
import com.skypass.core.designsystem.component.HeartButton
import com.skypass.core.designsystem.component.FilterChip
import com.skypass.core.designsystem.component.SkypassTextButton
import com.skypass.core.designsystem.component.stripes
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.designsystem.theme.pressScale
import com.skypass.core.designsystem.theme.reveal
import com.skypass.core.model.Airport
import com.skypass.core.model.Deal
import com.skypass.core.model.Destination
import com.skypass.core.model.ExploreCategory

/** In the traveller's currency (Settings), from US dollars. */
@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
internal fun usd(amount: Int): String = com.skypass.core.designsystem.theme.money(amount)

@Composable
fun ExploreRoute(
    onOpenFlights: () -> Unit,
    onOpenHotels: () -> Unit,
    onOpenCars: () -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val flights by rememberUpdatedState(onOpenFlights)
    val hotels by rememberUpdatedState(onOpenHotels)
    val cars by rememberUpdatedState(onOpenCars)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                ExploreEffect.OpenFlights -> flights()
                ExploreEffect.OpenHotels -> hotels()
                ExploreEffect.OpenCars -> cars()
            }
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(ExploreEvent.Refresh)
        onPauseOrDispose { }
    }
    ExploreScreen(state, viewModel::onEvent)
}

@Composable
fun ExploreScreen(state: ExploreUiState, onEvent: (ExploreEvent) -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val gridState = rememberLazyGridState()
    val focus = LocalFocusManager.current
    DarkStatusBar(true)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = modifier.fillMaxSize().background(colors.bg),
        contentPadding = PaddingValues(start = Gutter, end = Gutter, top = top, bottom = LocalBottomBarInset.current + 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        fullWidth("board") {
            BoardPanel(Modifier.bleed(Gutter)) {
                Row(Modifier.reveal(0), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.explore_headline),
                        style = SkypassTheme.typography.display,
                        color = colors.onBoard,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    state.origin?.let {
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Eyebrow(stringResource(R.string.explore_from), color = colors.onBoard2)
                            FlapText(it.code, tile = colors.boardRaised)
                        }
                    }
                }
                SearchField(
                    query = state.query,
                    onQueryChange = { onEvent(ExploreEvent.QueryChanged(it)) },
                    onClear = { onEvent(ExploreEvent.ClearQuery) },
                    onDone = { focus.clearFocus() },
                    modifier = Modifier.reveal(1),
                )
                AnimatedVisibility(!state.isSearching, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Signs(onEvent, Modifier.reveal(2))
                }
            }
        }
        if (!state.isSearching) {
            state.deal?.let { deal ->
                fullWidth("deal") {
                    DealCard(deal, onClick = { onEvent(ExploreEvent.DealTapped) }, modifier = Modifier.padding(top = 6.dp).reveal(3).animateItem())
                }
            }
        }
        fullWidth("chips") {
            CategoryChips(state.category, { onEvent(ExploreEvent.CategorySelected(it)) }, Modifier.reveal(4).bleed(Gutter))
        }

        when {
            state.error != null -> fullWidth("error") { OfflineCard(onRetry = { onEvent(ExploreEvent.Retry) }) }
            state.loading -> items(4, key = { "skeleton-$it" }) { SkeletonTile(it) }
            else -> {
                if (state.airportMatches.isNotEmpty()) {
                    fullWidth("airports-header") { Eyebrow(stringResource(R.string.explore_airports), modifier = Modifier.animateItem()) }
                    items(state.airportMatches, key = { "airport-${it.code}" }, span = { GridItemSpan(maxLineSpan) }) { airport ->
                        AirportRow(airport, onClick = { onEvent(ExploreEvent.AirportTapped(airport)) }, modifier = Modifier.animateItem())
                    }
                }
                items(
                    state.destinations.size,
                    key = { state.destinations[it].id },
                    span = { GridItemSpan(if (state.destinations.isWide(it)) maxLineSpan else 1) },
                ) { index ->
                    val destination = state.destinations[index]
                    DestinationTile(
                        destination,
                        wide = state.destinations.isWide(index),
                        saved = destination.id in state.savedIds,
                        onToggleSaved = { onEvent(ExploreEvent.ToggleSaved(destination)) },
                        onClick = { onEvent(ExploreEvent.DestinationTapped(destination)) },
                        modifier = Modifier.animateItem().reveal(5 + index / 2),
                    )
                }
                if (state.isEmpty) fullWidth("empty") { EmptyState(Modifier.animateItem()) }
            }
        }
    }
}

private val Gutter = 20.dp

private fun LazyGridScope.fullWidth(key: String, content: @Composable LazyGridItemScope.() -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

/** One full-width photo, then two pairs. The last photo widens too when it would sit next to a gap. */
private fun List<Destination>.isWide(index: Int): Boolean = index % 5 == 0 || (index == lastIndex && index % 5 % 2 == 1)

/** Lets a row run edge to edge past the grid's gutters (the chips scroll under the screen edge). */
private fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = (horizontal * 2).roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
    )
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

// ---------------------------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val hint = stringResource(R.string.explore_search_hint)
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(colors.boardRaised, Shapes.field)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(SkypassIcons.Search, contentDescription = null, tint = colors.onBoard2, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) Text(hint, style = SkypassTheme.typography.labelMd.copy(fontWeight = FontWeight.Normal), color = colors.onBoard2)
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = SkypassTheme.typography.labelMd.copy(color = colors.onBoard),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onDone() }),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = hint },
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(SkypassIcons.Close, contentDescription = stringResource(R.string.explore_clear_search), tint = colors.onBoard2, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AirportRow(airport: Airport, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier
            .pressScale(interaction)
            .fillMaxWidth()
            .clip(Shapes.sm)
            .background(colors.surface)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlapText(airport.code, style = SkypassTheme.typography.title)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.explore_fly_to, airport.city), style = SkypassTheme.typography.labelMd.copy(fontWeight = FontWeight.Bold), color = colors.ink)
            Text("${airport.name} · ${airport.country}", style = SkypassTheme.typography.caption, color = colors.text2, maxLines = 1)
        }
        Icon(SkypassIcons.ChevronRight, contentDescription = null, tint = colors.text2, modifier = Modifier.size(18.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Service tiles and deal
// ---------------------------------------------------------------------------------------------

/** Three airport signs: a yellow pictogram and where it leads. */
@Composable
private fun Signs(onEvent: (ExploreEvent) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Sign(stringResource(R.string.explore_flights), SkypassIcons.Plane, 45f, Modifier.weight(1f)) { onEvent(ExploreEvent.FlightsTapped) }
        Sign(stringResource(R.string.explore_hotels), SkypassIcons.Bed, 0f, Modifier.weight(1f)) { onEvent(ExploreEvent.HotelsTapped) }
        Sign(stringResource(R.string.explore_cars), SkypassIcons.Car, 0f, Modifier.weight(1f)) { onEvent(ExploreEvent.CarsTapped) }
    }
}

@Composable
private fun Sign(label: String, icon: ImageVector, iconRotation: Float, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // The icon sets off under the finger and rolls back.
    val move by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "signIcon")
    Column(
        modifier
            .pressScale(interaction, pressed = 0.94f)
            .clip(Shapes.card)
            .background(colors.boardRaised)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(38.dp).background(colors.accent, Shapes.tile), contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier
                    .graphicsLayer {
                        translationX = 5.dp.toPx() * move
                        translationY = if (iconRotation != 0f) -5.dp.toPx() * move else 0f
                    }
                    .size(22.dp)
                    .rotate(iconRotation),
            )
        }
        Text(label, style = SkypassTheme.typography.labelSm, color = colors.onBoard, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The deal: its photo, with the route on a departure board along the bottom. */
@Composable
private fun DealCard(deal: Deal, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val route = if (deal.nonstop) {
        stringResource(R.string.explore_nonstop_route, deal.originCode, deal.destinationCode)
    } else {
        stringResource(R.string.explore_route, deal.originCode, deal.destinationCode)
    }
    val from = stringResource(R.string.explore_from)
    val price = usd(deal.fromPriceUsd)
    var drawn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { drawn = true }
    Column(
        modifier
            .pressScale(interaction, pressed = 0.98f)
            .fillMaxWidth()
            .clip(Shapes.hero)
            .background(colors.panel)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = "${deal.title}. $route, $from $price" },
    ) {
        var photoShown by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().height(210.dp).clip(RectangleShape).then(if (photoShown) Modifier else Modifier.stripes(Color(deal.tone)))) {
            deal.imageUrl?.let { Photo(it, Modifier.matchParentSize().photoScrim(), onLoaded = { photoShown = true }) }
            PhotoTag(stringResource(R.string.explore_deal), Modifier.align(Alignment.TopStart).padding(12.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (deal.airlineCode == "NZ") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnzWordmark(height = 10.dp, tint = Color.White)
                        AnzKoru(size = 16.dp, tint = Color.White)
                    }
                }
                Text(deal.title, style = SkypassTheme.typography.figure, color = if (photoShown) Color.White else colors.onPastel)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlapText(deal.originCode, style = SkypassTheme.typography.figureSm, tile = colors.boardRaised)
            DashedRoute(Modifier.weight(1f), color = colors.onBoard, dashColor = colors.onBoard2, progress = draw(drawn, 900), planeBackground = colors.panel)
            FlapText(deal.destinationCode, style = SkypassTheme.typography.figureSm, tile = colors.boardRaised)
            Column(Modifier.padding(start = 6.dp), horizontalAlignment = Alignment.End) {
                Text(from, style = SkypassTheme.typography.caption, color = colors.onBoard2)
                Text(price, style = SkypassTheme.typography.figureSm, color = colors.onBoard)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Categories and grid
// ---------------------------------------------------------------------------------------------

@Composable
private fun CategoryChips(selected: ExploreCategory, onSelect: (ExploreCategory) -> Unit, modifier: Modifier = Modifier) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Gutter, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(ExploreCategory.entries) { category ->
            FilterChip(category.label, selected = category == selected, onClick = { onSelect(category) })
        }
    }
}

/** A photo with the place, its airport code and the fare printed on it. */
@Composable
private fun DestinationTile(
    destination: Destination,
    wide: Boolean,
    saved: Boolean,
    onToggleSaved: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val price = usd(destination.fromPriceUsd)
    val subtitle = stringResource(R.string.explore_country_price, destination.country, price)
    var photoShown by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(
            Modifier
                .pressScale(interaction)
                .fillMaxWidth()
                .height(if (wide) 190.dp else 216.dp)
                .clip(Shapes.card)
                .then(if (photoShown) Modifier else Modifier.stripes(Color(destination.tone)))
                .clickable(interaction, null, role = Role.Button, onClick = onClick)
                .clearAndSetSemantics { contentDescription = "${destination.city}, $subtitle" },
        ) {
            destination.imageUrl?.let { Photo(it, Modifier.matchParentSize().photoScrim(), onLoaded = { photoShown = true }) }
            val ink = if (photoShown) Color.White else colors.onPastel
            FlapText(
                destination.airportCode,
                Modifier.padding(12.dp),
                style = SkypassTheme.typography.title,
                color = colors.accent,
                tile = Color(0xFF101114),
            )
            Row(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        destination.city,
                        style = if (wide) SkypassTheme.typography.figure else SkypassTheme.typography.title,
                        color = ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(destination.country, style = SkypassTheme.typography.caption, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!wide) {
                        Text(
                            stringResource(R.string.explore_from_price, price),
                            style = SkypassTheme.typography.labelSm,
                            color = if (photoShown) colors.accent else ink,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
                if (wide) PhotoTag(stringResource(R.string.explore_from_price, price))
            }
        }
        // Outside the tile's merged semantics, so TalkBack reads it as its own button.
        HeartButton(
            saved = saved,
            onClick = onToggleSaved,
            saveLabel = stringResource(R.string.explore_save, destination.city),
            unsaveLabel = stringResource(R.string.explore_unsave, destination.city),
            size = 36.dp,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
        )
    }
}

@Composable
private fun Photo(url: String, modifier: Modifier = Modifier, onLoaded: () -> Unit = {}) {
    var loaded by remember { mutableStateOf(false) }
    AsyncImage(
        onSuccess = {
            loaded = true
            onLoaded()
        },
        model = ImageRequest.Builder(LocalPlatformContext.current).data(url).crossfade(true).build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.scrollParallax().photoSettle(loaded),
    )
}

/** Striped pastel tiles with light crossing them while the grid loads. */
@Composable
private fun SkeletonTile(index: Int) {
    val colors = SkypassTheme.colors
    val tones = listOf(colors.mint, colors.butter, colors.sky, colors.peach)
    Column(Modifier.shimmer(index), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(196.dp).clip(Shapes.card).stripes(tones[index % tones.size]))
        Box(Modifier.width(90.dp).height(12.dp).background(colors.border, Shapes.xs))
        Box(Modifier.width(120.dp).height(10.dp).background(colors.borderSoft, Shapes.xs))
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(
        modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(SkypassIcons.Compass, contentDescription = null, tint = colors.text2, modifier = Modifier.size(28.dp))
        Text(stringResource(R.string.explore_empty_title), style = SkypassTheme.typography.label, color = colors.ink)
        Text(stringResource(R.string.explore_empty_body), style = SkypassTheme.typography.bodySm, color = colors.text2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun OfflineCard(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, Shapes.heroLg)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(SkypassIcons.CloudOff, contentDescription = null, tint = colors.text2, modifier = Modifier.size(28.dp))
        Text(stringResource(R.string.explore_offline_title), style = SkypassTheme.typography.label, color = colors.ink)
        Text(stringResource(R.string.explore_offline_body), style = SkypassTheme.typography.bodySm, color = colors.text2, textAlign = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        SkypassTextButton(stringResource(R.string.explore_retry), onRetry, color = colors.brand)
    }
}
