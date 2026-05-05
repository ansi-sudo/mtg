package com.example.mtg.ui.navigation

import com.example.mtg.R
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.scanner.ScannerScreen
import com.example.mtg.ui.card.CardDetailScreen
import com.example.mtg.ui.collection.CollectionScreen
import com.example.mtg.ui.collection.ContainerScreen
import com.example.mtg.ui.collection.NewPlaceScreen
import com.example.mtg.ui.components.LocalNavAnimatedVisibilityScope
import com.example.mtg.ui.components.LocalSharedTransitionScope
import com.example.mtg.ui.decks.DeckScreen
import com.example.mtg.ui.decks.DecksScreen
import com.example.mtg.ui.decks.NewDeckScreen
import com.example.mtg.ui.home.HomeScreen
import com.example.mtg.ui.life.LifeCounterScreen
import com.example.mtg.ui.life.LifeSetupScreen
import com.example.mtg.ui.search.SearchScreen
import com.example.mtg.ui.settings.PageSettingsScreen
import com.example.mtg.ui.settings.ScanSettingsScreen
import com.example.mtg.ui.settings.SettingsScreen
import com.example.mtg.ui.user.AboutScreen
import com.example.mtg.ui.user.UserScreen

/*
 * Navigation 3: the back stack is just a list of Route objects that we own.
 *   - tabs: the stack is always [Home] or [Home, tab]; switching tabs resets it, so back
 *     from any tab goes to home and back from home leaves the app
 *   - everything else is pushed on top
 * No more string routes and arguments, a route is a data class with what the page needs.
 *
 * Tabs cross fade with a small slide in the direction of the tab, the card page only fades
 * so the card can fly in (a sliding page drags the shared element along with it).
 */

sealed interface Route {
    sealed interface Tab : Route

    data object Home : Tab
    data object Collection : Tab
    data object Decks : Tab
    data object Search : Tab
    data object User : Tab

    data class Container(val id: String) : Route
    data class CardDetail(val cardId: String, val sharedKey: String) : Route
    data class DeckDetail(val id: String) : Route
    data object Scanner : Route
    data object NewDeck : Route
    data object NewPlace : Route
    data object Settings : Route
    data object PagesSettings : Route
    data object ScanningSettings : Route
    data object About : Route
    data object LifeSetup : Route
    data class LifeCounter(val pickFirst: Boolean = false) : Route
}

private data class TabItem(val tab: Route.Tab, val label: String, val icon: Int, val selectedIcon: Int)

private val tabs = listOf(
    TabItem(Route.Home, "Home", R.drawable.ic_home, R.drawable.ic_home_filled),
    TabItem(Route.Collection, "Collection", R.drawable.ic_playing_cards, R.drawable.ic_playing_cards_filled),
    TabItem(Route.Search, "Search", R.drawable.ic_search, R.drawable.ic_search_filled),
    TabItem(Route.Decks, "Decks", R.drawable.ic_style, R.drawable.ic_style_filled),
    TabItem(Route.User, "User", R.drawable.ic_person, R.drawable.ic_person_filled),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation() {
    val backStack: SnapshotStateList<Route> = remember { mutableStateListOf(Route.Home) }
    val current = backStack.last()
    val currentTab = backStack.lastOrNull { it is Route.Tab } as? Route.Tab ?: Route.Home
    // life counter and new place take the whole screen, no bottom bar
    val showBar = current !is Route.LifeCounter && current !is Route.LifeSetup && current !is Route.NewPlace

    fun selectTab(tab: Route.Tab) {
        val onTab = backStack.lastOrNull { it is Route.Tab } as? Route.Tab ?: Route.Home
        if (tab != onTab) tabSlideFrom = if (tabs.indexOfFirst { it.tab == tab } > tabs.indexOfFirst { it.tab == onTab }) 1 else -1
        backStack.clear()
        backStack.add(Route.Home)
        if (tab != Route.Home) backStack.add(tab)
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun openCard(cardId: String, sharedKey: String) = backStack.add(Route.CardDetail(cardId, sharedKey))

    Scaffold(
        // pages handle the status bar themselves (top app bars do it already)
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBar) ShortNavigationBar {
                tabs.forEach { item ->
                    val selected = currentTab == item.tab
                    ShortNavigationBarItem(
                        selected = selected,
                        onClick = { selectTab(item.tab) },
                        icon = { Icon(painterResource(if (selected) item.selectedIcon else item.icon), contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        }
    ) { padding ->
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { back() },
                    modifier = Modifier.padding(padding),
                    transitionSpec = { pageForward() },
                    popTransitionSpec = { pageBack() },
                    predictivePopTransitionSpec = { pageBack() },
                    entryProvider = entryProvider {
                        entry<Route.Home>(metadata = TabTransitions) {
                            Page {
                                HomeScreen(
                                    onCardClick = { card, key -> openCard(card.id, key) },
                                    onOpenCollection = { selectTab(Route.Collection) },
                                    onOpenDecks = { selectTab(Route.Decks) },
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                    onLifeCounter = { backStack.add(Route.LifeSetup) },
                                )
                            }
                        }
                        entry<Route.Collection>(metadata = TabTransitions) {
                            Page {
                                CollectionScreen(
                                    onContainerClick = { backStack.add(Route.Container(it.id)) },
                                    onCardClick = { card, key -> openCard(card.id, key) },
                                    onNewPlace = { backStack.add(Route.NewPlace) },
                                )
                            }
                        }
                        entry<Route.Search>(metadata = TabTransitions) {
                            Page { SearchScreen(onCardClick = { card, key -> openCard(card.id, key) }) }
                        }
                        entry<Route.Decks>(metadata = TabTransitions) {
                            Page {
                                DecksScreen(
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                    onNewDeck = { backStack.add(Route.NewDeck) },
                                )
                            }
                        }
                        entry<Route.User>(metadata = TabTransitions) {
                            Page {
                                UserScreen(
                                    onLifeClick = { backStack.add(Route.LifeSetup) },
                                    onScanClick = { backStack.add(Route.Scanner) },
                                    onSettingsClick = { backStack.add(Route.Settings) },
                                    onAboutClick = { backStack.add(Route.About) },
                                )
                            }
                        }
                        entry<Route.NewPlace> {
                            Page {
                                NewPlaceScreen(
                                    onClose = { back() },
                                    onCreate = { name, type ->
                                        val place = CollectionStore.createContainer(name, type)
                                        backStack[backStack.lastIndex] = Route.Container(place.id)
                                    },
                                )
                            }
                        }
                        entry<Route.Container> { route ->
                            Page {
                                ContainerScreen(
                                    containerId = route.id,
                                    onCardClick = { card, key -> openCard(card.id, key) },
                                    onBack = { back() },
                                )
                            }
                        }
                        entry<Route.NewDeck> {
                            Page {
                                NewDeckScreen(
                                    onCreate = { name, format, status ->
                                        val deck = DeckStore.create(name, format, status)
                                        backStack[backStack.lastIndex] = Route.DeckDetail(deck.id)
                                    },
                                    onBack = { back() },
                                )
                            }
                        }
                        entry<Route.DeckDetail> { route ->
                            Page {
                                DeckScreen(
                                    deckId = route.id,
                                    onCardClick = { openCard(it.id, it.id) },
                                    onBack = { back() },
                                )
                            }
                        }
                        entry<Route.LifeSetup> {
                            Page {
                                LifeSetupScreen(
                                    onBack = { back() },
                                    onStart = { pickFirst -> backStack[backStack.lastIndex] = Route.LifeCounter(pickFirst) },
                                )
                            }
                        }
                        entry<Route.LifeCounter> { route ->
                            Page {
                                Box(Modifier.systemBarsPadding()) {
                                    LifeCounterScreen(
                                        pickFirstOnStart = route.pickFirst,
                                        onNewGame = { backStack[backStack.lastIndex] = Route.LifeSetup },
                                    )
                                }
                            }
                        }
                        entry<Route.Scanner> { Page { Box(Modifier.statusBarsPadding()) { ScannerScreen() } } }
                        entry<Route.Settings> {
                            Page { SettingsScreen(onBack = { back() }, onPages = { backStack.add(Route.PagesSettings) }, onScanning = { backStack.add(Route.ScanningSettings) }) }
                        }
                        entry<Route.PagesSettings> { Page { PageSettingsScreen(onBack = { back() }) } }
                        entry<Route.ScanningSettings> { Page { ScanSettingsScreen(onBack = { back() }) } }
                        entry<Route.About> { Page { AboutScreen(onBack = { back() }) } }
                        entry<Route.CardDetail>(metadata = CardPageTransitions) { route ->
                            // after process death only the id survives, so the card may have to be fetched again
                            val card by produceState(CardCache.get(route.cardId), route.cardId) {
                                if (value == null) value = runCatching { CardCache.fetch(route.cardId) }.getOrNull()
                            }
                            Page { card?.let { CardDetailScreen(it, sharedKey = route.sharedKey, onBack = { back() }) } }
                        }
                    },
                )
            }
        }
    }
}

private fun <T> pageMotion() = tween<T>(320, easing = FastOutSlowInEasing)

private fun pageForward(): ContentTransform =
    slideInHorizontally(pageMotion()) { it } togetherWith
        slideOutHorizontally(pageMotion()) { -it / 4 }

private fun pageBack(): ContentTransform =
    slideInHorizontally(pageMotion()) { -it / 4 } togetherWith
        slideOutHorizontally(pageMotion()) { it }

private val CardPageTransitions: Map<String, Any> =
    NavDisplay.transitionSpec {
        fadeIn(tween(300)) togetherWith ExitTransition.KeepUntilTransitionsFinished
    } + NavDisplay.popTransitionSpec {
        EnterTransition.None togetherWith fadeOut(tween(300))
    } + NavDisplay.predictivePopTransitionSpec {
        EnterTransition.None togetherWith fadeOut(tween(300))
    }

// +1 = the new tab is to the right of the old one
private var tabSlideFrom = 1

private fun tabTransition(from: Int): ContentTransform =
    (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { width -> from * width / 12 } +
        fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing))) togetherWith
        (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { width -> -from * width / 12 } +
            fadeOut(tween(90, easing = FastOutLinearInEasing)))

private val TabTransitions: Map<String, Any> =
    NavDisplay.transitionSpec { tabTransition(tabSlideFrom) } +
        NavDisplay.popTransitionSpec { tabTransition(-1) } +
        NavDisplay.predictivePopTransitionSpec { tabTransition(-1) }

// pages get a background so the one sliding over doesn't show the one below through it
@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(
            LocalNavAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
            content = content,
        )
    }
}
