package com.skypass.feature.hotels

import com.skypass.core.designsystem.component.BoardPanel
import com.skypass.core.designsystem.component.BoardTopBar
import com.skypass.core.designsystem.component.Eyebrow
import com.skypass.core.designsystem.component.Perforation
import com.skypass.core.designsystem.component.PhotoTag
import com.skypass.core.designsystem.component.RollingText
import com.skypass.core.designsystem.component.photoScrim
import com.skypass.core.designsystem.component.scrollParallax
import com.skypass.core.designsystem.theme.photoSettle
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import java.time.LocalDate
import com.skypass.core.designsystem.theme.shimmer
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.skypass.core.designsystem.component.HeartButton
import com.skypass.core.designsystem.component.FilterChip
import com.skypass.core.designsystem.component.IconCircleButton
import com.skypass.core.designsystem.component.SkypassTextButton
import com.skypass.core.designsystem.component.stripes
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Shapes
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.designsystem.theme.SoftShadow
import com.skypass.core.designsystem.theme.pressScale
import com.skypass.core.designsystem.theme.reveal
import com.skypass.core.designsystem.theme.softShadow
import com.skypass.core.model.Hotel
import com.skypass.core.model.HotelFilter
import com.skypass.core.model.Stay
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

/** In the traveller's currency (Settings), from US dollars. */
@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
internal fun usd(amount: Int): String = com.skypass.core.designsystem.theme.money(amount)

private val DayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val Day = DateTimeFormatter.ofPattern("d", Locale.getDefault())

/** "20–27 Nov" or "28 Nov – 3 Dec". */
internal fun Stay.dateRange(): String =
    if (checkIn.month == checkOut.month) "${checkIn.format(Day)}–${checkOut.format(DayMonth)}"
    else "${checkIn.format(DayMonth)} – ${checkOut.format(DayMonth)}"

@Composable
fun HotelsRoute(onBack: () -> Unit, onOpenMyTrips: () -> Unit, viewModel: HotelsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val back by rememberUpdatedState(onBack)
    val openTrips by rememberUpdatedState(onOpenMyTrips)
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                HotelsEffect.OpenMyTrips -> openTrips()
                is HotelsEffect.OpenMap -> {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(effect.query)))
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        // No maps app: open the web map instead.
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/" + Uri.encode(effect.query))),
                        )
                    }
                }
            }
        }
    }
    HotelsScreen(state, viewModel::onEvent, onBack = { back() })
}

@Composable
fun HotelsScreen(state: HotelsUiState, onEvent: (HotelsEvent) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(modifier.fillMaxSize().background(colors.bg)) {
        BoardTopBar(stringResource(R.string.hotels_top), onBack = onBack) {
            IconCircleButton(
                SkypassIcons.Map,
                stringResource(R.string.hotels_map),
                { onEvent(HotelsEvent.OpenMap) },
                container = colors.boardRaised,
                tint = colors.onBoard,
                iconSize = 19.dp,
            )
        }
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            contentPadding = PaddingValues(bottom = bottom + 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f),
        ) {
            item(key = "board") { StayBoard(state.stay, onEdit = { onEvent(HotelsEvent.EditStay) }) }
            item(key = "filters") {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(HotelFilter.entries) { filter ->
                        FilterChip(filter.label, selected = filter == state.filter, onClick = { onEvent(HotelsEvent.SelectFilter(filter)) })
                    }
                }
            }
            when {
                state.error != null -> item(key = "error") { Box(Modifier.padding(horizontal = 20.dp)) { OfflineCard(onRetry = { onEvent(HotelsEvent.Retry) }) } }
                state.loading || state.stay == null -> items(2, key = { "skeleton-$it" }) { Box(Modifier.padding(horizontal = 20.dp)) { SkeletonCard(it) } }
                state.isEmpty -> item(key = "empty") {
                    Text(
                        stringResource(R.string.hotels_empty),
                        style = SkypassTheme.typography.labelMd.copy(fontWeight = FontWeight.Normal),
                        color = colors.text2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 20.dp).animateItem(),
                    )
                }
                else -> {
                    val stay = state.stay
                    items(state.hotels.size, key = { state.hotels[it].id }) { index ->
                        val hotel = state.hotels[index]
                        HotelCard(
                            hotel = hotel,
                            nights = stay.nights,
                            saved = hotel.id in state.savedIds,
                            onToggleSaved = { onEvent(HotelsEvent.ToggleSaved(hotel)) },
                            onViewRooms = { onEvent(HotelsEvent.ViewRooms(hotel)) },
                            modifier = Modifier.padding(horizontal = 20.dp).animateItem().reveal(index.coerceAtMost(4)),
                        )
                    }
                }
            }
        }
    }

    state.draft?.let { StaySheet(it, state.firstBookableDate, onEvent) }
    state.rooms?.let { sheet -> state.stay?.let { RoomsSheet(sheet, it, onEvent) } }
}

// ---------------------------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------------------------

/** The city and the stay on a board. All of it opens the stay's editor. */
@Composable
private fun StayBoard(stay: Stay?, onEdit: () -> Unit) {
    val colors = SkypassTheme.colors
    BoardPanel {
        if (stay == null) {
            Box(Modifier.fillMaxWidth().height(150.dp).shimmer().background(colors.boardRaised, Shapes.card))
            return@BoardPanel
        }
        Text(
            stringResource(R.string.hotels_title, stay.city),
            style = SkypassTheme.typography.display,
            color = colors.onBoard,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.reveal(0),
        )
        val interaction = remember { MutableInteractionSource() }
        Column(
            Modifier
                .reveal(1)
                .pressScale(interaction, 0.98f)
                .fillMaxWidth()
                .clip(Shapes.card)
                .background(colors.boardRaised)
                .clickable(interaction, null, role = Role.Button, onClickLabel = stringResource(R.string.hotels_edit_stay), onClick = onEdit)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StayDate(stringResource(R.string.hotels_check_in), stay.checkIn, Alignment.Start, Modifier.weight(1f))
                Text(
                    pluralStringResource(R.plurals.hotels_nights, stay.nights, stay.nights),
                    style = SkypassTheme.typography.labelSm,
                    color = colors.onAccent,
                    modifier = Modifier.background(colors.accent, Shapes.pill).padding(horizontal = 12.dp, vertical = 6.dp),
                )
                StayDate(stringResource(R.string.hotels_check_out), stay.checkOut, Alignment.End, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(SkypassIcons.User, contentDescription = null, tint = colors.onBoard2, modifier = Modifier.size(16.dp))
                Text(
                    pluralStringResource(R.plurals.hotels_rooms, stay.rooms, stay.rooms) + ", " + pluralStringResource(R.plurals.hotels_guests, stay.guests, stay.guests),
                    style = SkypassTheme.typography.bodySm,
                    color = colors.onBoard2,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.hotels_change), style = SkypassTheme.typography.labelSm, color = colors.accent)
            }
        }
    }
}

@Composable
private fun StayDate(label: String, date: LocalDate, align: Alignment.Horizontal, modifier: Modifier = Modifier) {
    val colors = SkypassTheme.colors
    Column(modifier, horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Eyebrow(label, color = colors.onBoard2)
        RollingText(date.format(DayMonth), style = SkypassTheme.typography.figureSm, color = colors.onBoard)
        Text(date.format(Weekday), style = SkypassTheme.typography.caption, color = colors.onBoard2)
    }
}

private val Weekday = DateTimeFormatter.ofPattern("EEEE")

// ---------------------------------------------------------------------------------------------
// Hotel card (board 09)
// ---------------------------------------------------------------------------------------------

@Composable
private fun HotelCard(
    hotel: Hotel,
    nights: Int,
    saved: Boolean,
    onToggleSaved: () -> Unit,
    onViewRooms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SkypassTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .softShadow(SoftShadow.Card, Shapes.hero)
            .clip(Shapes.hero)
            .background(colors.surface),
    ) {
        var shown by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth().height(232.dp).clip(RectangleShape).then(if (shown) Modifier else Modifier.stripes(colors.lavender))) {
            if (hotel.imageUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalPlatformContext.current).data(hotel.imageUrl).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { shown = true },
                    modifier = Modifier.matchParentSize().photoScrim().scrollParallax().photoSettle(shown),
                )
            }
            val rating = String.format(Locale.US, "%.1f", hotel.rating)
            val reviews = pluralStringResource(R.plurals.hotels_reviews, hotel.reviewCount, NumberFormat.getIntegerInstance().format(hotel.reviewCount))
            val ratingLabel = stringResource(R.string.hotels_rating, rating) + ", " + reviews
            Row(
                Modifier
                    .padding(12.dp)
                    .background(Color(0xFF101114), Shapes.tile)
                    .padding(4.dp)
                    .clearAndSetSemantics { contentDescription = ratingLabel },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PhotoTag(rating)
                Text(reviews, style = SkypassTheme.typography.caption, color = Color.White, modifier = Modifier.padding(end = 6.dp))
            }
            HeartButton(
                saved = saved,
                onClick = onToggleSaved,
                saveLabel = stringResource(R.string.hotels_save),
                unsaveLabel = stringResource(R.string.hotels_unsave),
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
            )
            val ink = if (shown) Color.White else colors.onPastel
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val starsLabel = stringResource(R.string.hotels_stars, hotel.stars)
                Text(
                    "★".repeat(hotel.stars),
                    style = SkypassTheme.typography.caption.copy(letterSpacing = 2.sp),
                    color = if (shown) colors.accent else colors.onPastel,
                    modifier = Modifier.semantics { contentDescription = starsLabel },
                )
                Text(hotel.name, style = SkypassTheme.typography.figureSm, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.hotels_area, hotel.area, formatKm(hotel.distanceKm)), style = SkypassTheme.typography.bodySm, color = ink)
            }
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(hotel.amenities.joinToString(", "), style = SkypassTheme.typography.bodySm, color = colors.text2)
            if (hotel.freeCancellation) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(SkypassIcons.Check, contentDescription = null, tint = colors.brand, modifier = Modifier.size(14.dp))
                    Text(stringResource(R.string.hotels_free_cancel), style = SkypassTheme.typography.labelSm, color = colors.brand)
                }
            }
        }
        Perforation(notchColor = colors.bg, modifier = Modifier.padding(vertical = 6.dp))
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(usd(hotel.pricePerNightUsd), style = SkypassTheme.typography.figure, color = colors.ink)
                    Text(
                        stringResource(R.string.hotels_per_night),
                        style = SkypassTheme.typography.caption,
                        color = colors.text2,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                Text(
                    pluralStringResource(R.plurals.hotels_nights_total, nights, usd(hotel.pricePerNightUsd * nights), nights),
                    style = SkypassTheme.typography.caption,
                    color = colors.text2,
                )
            }
            ViewRoomsButton(onViewRooms)
        }
    }
}

@Composable
private fun ViewRoomsButton(onClick: () -> Unit) {
    val colors = SkypassTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .pressScale(interaction)
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.accent)
            .clickable(interaction, null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.hotels_view_rooms), style = SkypassTheme.typography.labelMd.copy(fontWeight = FontWeight.Bold), color = colors.onAccent)
    }
}

private fun formatKm(km: Double): String = if (km % 1.0 == 0.0) km.toInt().toString() else String.format(Locale.US, "%.1f", km)

@Composable
private fun SkeletonCard(index: Int) {
    val colors = SkypassTheme.colors
    Column(
        Modifier.fillMaxWidth().shimmer(index).clip(Shapes.hero).background(colors.surface),
    ) {
        Box(Modifier.fillMaxWidth().height(232.dp).stripes(if (index == 0) colors.lavender else colors.sky))
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.width(180.dp).height(14.dp).background(colors.border, Shapes.xs))
            Box(Modifier.width(120.dp).height(10.dp).background(colors.borderSoft, Shapes.xs))
            Box(Modifier.width(220.dp).height(24.dp).background(colors.borderSoft, Shapes.xs))
        }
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
        Text(stringResource(R.string.hotels_offline_title), style = SkypassTheme.typography.label, color = colors.ink)
        Text(stringResource(R.string.hotels_offline_body), style = SkypassTheme.typography.bodySm, color = colors.text2, textAlign = TextAlign.Center)
        Spacer(Modifier.height(2.dp))
        SkypassTextButton(stringResource(R.string.hotels_retry), onRetry, color = colors.brand)
    }
}
