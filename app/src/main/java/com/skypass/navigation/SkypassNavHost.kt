package com.skypass.navigation

import com.skypass.core.designsystem.theme.LocalBottomBarInset
import com.skypass.core.designsystem.component.BottomBarHeight
import com.skypass.core.designsystem.component.panel
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.skypass.core.designsystem.theme.LocalSharedTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.skypass.core.designsystem.component.BottomBarItem
import com.skypass.core.designsystem.component.SkypassBottomBar
import com.skypass.core.designsystem.icon.SkypassIcons
import com.skypass.core.designsystem.theme.Motion
import com.skypass.core.designsystem.theme.SkypassTheme
import com.skypass.core.model.StartScreen
import com.skypass.feature.auth.navigation.SignInDestination
import com.skypass.feature.auth.navigation.signInScreen
import com.skypass.feature.home.navigation.HomeDestination
import com.skypass.feature.booking.navigation.BookingDestination
import com.skypass.feature.booking.navigation.bookingScreen
import com.skypass.feature.confirmation.navigation.ConfirmationDestination
import com.skypass.feature.confirmation.navigation.confirmationScreen
import com.skypass.feature.payment.navigation.PaymentDestination
import com.skypass.feature.payment.navigation.paymentScreen
import com.skypass.feature.home.navigation.homeScreen
import com.skypass.feature.explore.navigation.ExploreDestination
import com.skypass.feature.explore.navigation.exploreScreen
import com.skypass.feature.hotels.navigation.HotelsDestination
import com.skypass.feature.hotels.navigation.hotelsScreen
import com.skypass.feature.cars.navigation.CarsDestination
import com.skypass.feature.cars.navigation.carsScreen
import com.skypass.feature.onboarding.navigation.OnboardingDestination
import com.skypass.feature.onboarding.navigation.onboardingScreen
import com.skypass.feature.results.navigation.ResultsDestination
import com.skypass.feature.results.navigation.resultsScreen
import com.skypass.feature.results.navigation.toResultsDestination
import com.skypass.core.model.Cabin
import com.skypass.feature.profile.navigation.PassengersDestination
import com.skypass.feature.profile.navigation.PaymentMethodsDestination
import com.skypass.feature.profile.navigation.paymentMethodsScreen
import com.skypass.feature.profile.navigation.ProfileDestination
import com.skypass.feature.profile.navigation.passengersScreen
import com.skypass.feature.profile.navigation.profileScreen
import com.skypass.feature.saved.navigation.SavedDestination
import com.skypass.feature.saved.navigation.savedScreen
import com.skypass.feature.settings.navigation.SettingsDestination
import com.skypass.feature.settings.navigation.settingsScreen
import com.skypass.feature.trips.navigation.TripsDestination
import com.skypass.feature.trips.navigation.tripsScreen
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

/** The four tabs from the board, icon-only with an active dot. */
private enum class Tab(val route: Any, val routeClass: KClass<*>, val item: BottomBarItem) {
    Home(HomeDestination, HomeDestination::class, BottomBarItem("Home", SkypassIcons.Home, SkypassIcons.HomeFilled)),
    Explore(ExploreDestination, ExploreDestination::class, BottomBarItem("Explore", SkypassIcons.Compass, SkypassIcons.Compass)),
    Saved(SavedDestination, SavedDestination::class, BottomBarItem("Saved", SkypassIcons.Bookmark, SkypassIcons.BookmarkFilled)),
    Profile(ProfileDestination, ProfileDestination::class, BottomBarItem("Profile", SkypassIcons.User, SkypassIcons.User)),
}

private fun NavDestination?.tab(): Tab? = Tab.entries.firstOrNull { tab -> this?.hierarchy?.any { it.hasRoute(tab.routeClass) } == true }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SkypassNavHost(startScreen: StartScreen) {
    val navController = rememberNavController()
    val start: Any = when (startScreen) {
        StartScreen.Onboarding -> OnboardingDestination
        StartScreen.SignIn -> SignInDestination
        StartScreen.Home -> HomeDestination
    }
    val backStack by navController.currentBackStackEntryAsState()
    val currentTab = backStack?.destination.tab()
    var lastTab by rememberSaveable { mutableStateOf(Tab.Home) }
    if (currentTab != null && currentTab != lastTab) lastTab = currentTab
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize()) {
        // One shared layout for the whole graph: a ticket can morph into the next screen.
        SharedTransitionLayout {
            CompositionLocalProvider(
                LocalSharedTransitionScope provides this,
                LocalBottomBarInset provides BottomBarHeight + BottomBarGap + navBarInset,
            ) {
            NavHost(
                navController = navController,
                startDestination = start,
                modifier = Modifier.fillMaxSize(),
                enterTransition = {
                    val step = tabStep(initialState.destination, targetState.destination)
                    if (step != 0) {
                        // Tabs sit side by side: the next one arrives from its own side.
                        slideInHorizontally(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { step * it / 10 } + fadeIn(tween(Motion.TAB))
                    } else {
                        slideIntoContainer(SlideDirection.Start, tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { it / 6 } +
                            fadeIn(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate))
                    }
                },
                exitTransition = {
                    if (targetState.destination.hasRoute(ResultsDestination::class)) {
                        // Home slides away as the search plane pulls the results in.
                        slideOutHorizontally(tween(520, easing = Motion.EmphasizedAccelerate)) { -it / 5 } + fadeOut(tween(360))
                    } else if (tabStep(initialState.destination, targetState.destination) != 0) {
                        fadeOut(tween(Motion.TAB_EXIT))
                    } else {
                        // The screen underneath steps back a little, and comes forward again on Back.
                        scaleOut(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate), targetScale = 0.96f) + fadeOut(tween(Motion.EXIT))
                    }
                },
                popEnterTransition = {
                    val step = tabStep(initialState.destination, targetState.destination)
                    if (step != 0) {
                        slideInHorizontally(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { step * it / 10 } + fadeIn(tween(Motion.TAB))
                    } else {
                        scaleIn(tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate), initialScale = 0.96f) + fadeIn(tween(Motion.TAB))
                    }
                },
                popExitTransition = {
                    if (tabStep(initialState.destination, targetState.destination) != 0) {
                        fadeOut(tween(Motion.TAB_EXIT))
                    } else {
                        slideOutOfContainer(SlideDirection.End, tween(Motion.SCREEN, easing = Motion.EmphasizedDecelerate)) { it / 5 } +
                            fadeOut(tween(Motion.EXIT))
                    }
                },
            ) {
                onboardingScreen(onFinished = { navController.replaceAll(SignInDestination) })
                signInScreen(onSignedIn = { navController.replaceAll(HomeDestination) })

                homeScreen(
                    onSearch = { navController.ifSettled { navigate(it.toResultsDestination()) } },
                    onSeeAllTrips = { navController.ifSettled { navigate(TripsDestination()) } },
                    onSeeAllDestinations = { navController.switchTab(Tab.Explore) },
                )
                exploreScreen(
                    onOpenFlights = { navController.switchTab(Tab.Home) },
                    onOpenHotels = { navController.ifSettled { navigate(HotelsDestination()) } },
                    onOpenCars = { navController.ifSettled { navigate(CarsDestination) } },
                )
                // After booking, My trips replaces the booking screen, so Back goes where the traveller came from.
                hotelsScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onOpenMyTrips = {
                        navController.ifSettled { navigate(TripsDestination("Stays")) { popUpTo<HotelsDestination> { inclusive = true } } }
                    },
                )
                carsScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onOpenMyTrips = {
                        navController.ifSettled { navigate(TripsDestination("Cars")) { popUpTo<CarsDestination> { inclusive = true } } }
                    },
                )
                tripsScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onBoardingPass = { navController.ifSettled { navigate(ConfirmationDestination(it)) } },
                    onFindFlights = { navController.switchTab(Tab.Home) },
                    onFindStays = { navController.ifSettled { navigate(HotelsDestination()) } },
                    onFindCars = { navController.ifSettled { navigate(CarsDestination) } },
                )
                savedScreen(
                    onBookFlight = { instanceId ->
                        navController.ifSettled { navigate(BookingDestination(instanceId, null, 1, Cabin.Economy.apiValue)) }
                    },
                    onOpenHotels = { city -> navController.ifSettled { navigate(HotelsDestination(city)) } },
                    onSearchFlights = { navController.switchTab(Tab.Home) },
                    onOpenExplore = { navController.switchTab(Tab.Explore) },
                )
                profileScreen(
                    onSettings = { navController.ifSettled { navigate(SettingsDestination) } },
                    onPassengers = { navController.ifSettled { navigate(PassengersDestination) } },
                    onPaymentMethods = { navController.ifSettled { navigate(PaymentMethodsDestination) } },
                    onSaved = { navController.switchTab(Tab.Saved) },
                    onTrips = { navController.ifSettled { navigate(TripsDestination()) } },
                )
                passengersScreen(onBack = { navController.ifSettled { popBackStack() } })
                paymentMethodsScreen(onBack = { navController.ifSettled { popBackStack() } })
                settingsScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onSignedOut = {
                        // The tabs keep their screens for a return; the next account must not find them.
                        Tab.entries.forEach { navController.clearBackStack(it.route) }
                        navController.replaceAll(SignInDestination)
                    },
                )
                resultsScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onPickReturn = { navController.ifSettled { navigate(it) } },
                    onFlightSelected = { selection ->
                        navController.ifSettled {
                            navigate(BookingDestination(selection.outboundInstanceId, selection.returnInstanceId, selection.adults, selection.cabin.apiValue))
                        }
                    },
                )
                bookingScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onContinue = { r -> navController.ifSettled { navigate(PaymentDestination.from(r.legs, r.passengerIds, r.cabin, r.bags)) } },
                )
                paymentScreen(
                    onBack = { navController.ifSettled { popBackStack() } },
                    onPaid = { ids ->
                        // Paid: the booking flow is done, so Back from the boarding pass goes home.
                        navController.navigate(ConfirmationDestination(ids.joinToString(","))) {
                            popUpTo(HomeDestination)
                        }
                    },
                )
                // A fresh Home so the new trip shows up straight away.
                confirmationScreen(onHome = { navController.replaceAll(HomeDestination) })
            }

            }
        }
        // Tab screens scroll edge to edge; keep the clock readable over them. Home has its own sky there.
        if (currentTab != null && currentTab != Tab.Home) {
            // Explore opens with a dark board, so the clock sits on the same colour.
            val clock by animateColorAsState(
                if (currentTab == Tab.Explore) SkypassTheme.colors.panel else SkypassTheme.colors.bg,
                tween(Motion.TAB),
                label = "clock",
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(clock),
            )
        }

        AnimatedVisibility(
            visible = currentTab != null,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(),
            exit = slideOutVertically(tween(Motion.EXIT)) { it } + fadeOut(tween(Motion.EXIT)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            // The page fades out under the bar, so nothing reads through the gap below it.
            val bg = SkypassTheme.colors.bg
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to bg.copy(alpha = 0f), 0.55f to bg.copy(alpha = 0.9f), 1f to bg))
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = navBarInset + BottomBarGap),
            ) {
                SkypassBottomBar(
                    items = Tab.entries.map { it.item },
                    // While the bar leaves, its marker stays on the tab it left from.
                    selectedIndex = lastTab.ordinal,
                    onSelect = { navController.switchTab(Tab.entries[it]) },
                )
            }
        }
    }
}

/** Space between the floating tab bar and the system navigation bar. */
private val BottomBarGap = 8.dp

/** Which way a tab switch goes: 1 to a later tab, -1 to an earlier one, 0 when it isn't one. */
private fun tabStep(from: NavDestination, to: NavDestination): Int {
    val a = from.tab() ?: return 0
    val b = to.tab() ?: return 0
    return b.ordinal.compareTo(a.ordinal)
}

/**
 * Standard tab switching: one copy of each tab, state saved and restored. Pops to Home, the tabs'
 * root, rather than the graph's start: after sign-in the start (onboarding / sign-in) is no longer
 * on the back stack, and popping to it would stack a second Home on every switch.
 */
private fun NavHostController.switchTab(tab: Tab) {
    navigate(tab.route) {
        popUpTo<HomeDestination> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Runs a tap's navigation only while the screen it came from is fully shown. A second tap during
 * the transition would otherwise pop one screen too many, or open the next one twice.
 */
private inline fun NavHostController.ifSettled(go: NavHostController.() -> Unit) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) go()
}

/** Navigate to [route] and clear the back stack, so Back doesn't return to sign-in or onboarding. */
private fun NavHostController.replaceAll(route: Any) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
