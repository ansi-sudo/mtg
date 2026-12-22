package com.example.mtg.ui.navigation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.IntRect
import androidx.compose.animation.core.MutableTransitionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.Layout

import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.animation.core.spring
import com.example.mtg.data.settings.ThemeSettings
import com.example.mtg.data.settings.TabTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.ContentTransform
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.EnterExitState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.res.painterResource
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import com.example.mtg.R
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.scanner.ScannerScreen
import com.example.mtg.scanner.foundCardKey
import com.example.mtg.ui.card.CardDetailScreen
import com.example.mtg.ui.collection.CollectionScreen
import com.example.mtg.ui.collection.ContainerScreen
import com.example.mtg.ui.collection.collectionState
import com.example.mtg.ui.home.HomeScreen
import com.example.mtg.ui.home.homeState
import com.example.mtg.ui.life.LifeCounterScreen
import com.example.mtg.ui.life.LifeSetupScreen
import com.example.mtg.ui.components.LocalNavAnimatedVisibilityScope
import com.example.mtg.ui.components.LocalSharedTransitionScope
import com.example.mtg.ui.components.CARD_FLIGHT_MILLIS
import com.example.mtg.ui.components.CardFlightEasing
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.ui.decks.DeckScreen
import com.example.mtg.ui.decks.NewDeckScreen
import com.example.mtg.ui.collection.NewPlaceScreen
import com.example.mtg.ui.decks.DecksScreen
import com.example.mtg.ui.decks.summarize
import com.example.mtg.ui.user.AboutScreen
import com.example.mtg.ui.user.UserScreen
import com.example.mtg.ui.settings.AppearanceSettingsScreen
import com.example.mtg.ui.settings.PageSection
import com.example.mtg.ui.settings.PageSettingsScreen
import com.example.mtg.ui.settings.ScanSettingsScreen
import com.example.mtg.ui.settings.PriceSettingsScreen
import com.example.mtg.ui.settings.icon
import com.example.mtg.data.settings.ScanMode
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.ui.settings.SettingsScreen
import com.example.mtg.ui.search.SearchScreen

sealed interface Route {
    sealed interface Tab : Route

    data object Home : Tab
    data object Collection : Tab
    data object Decks : Tab
    data object Search : Tab
    data object User : Tab

    data class Container(val id: String) : Route
    data class CardDetail(val cardId: String, val sharedKey: String, val finish: Finish? = null) : Route
    data class DeckDetail(val id: String) : Route
    data class Scanner(val bulk: Boolean = false, val deckId: String? = null) : Route
    data object NewDeck : Route
    data object NewPlace : Route
    data object Settings : Route
    data object AppearanceSettings : Route
    data class PagesSettings(val section: PageSection) : Route
    data object ScanningSettings : Route
    data object PricesSettings : Route
    data object About : Route
    data object LifeSetup : Route
    data class LifeCounter(val pickFirst: Boolean = false) : Route
}

private data class TabItem(val tab: Route.Tab, val label: String, @param:DrawableRes val icon: Int, @param:DrawableRes val selectedIcon: Int)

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
    val onTabLevel = current is Route.Tab

    fun selectTab(tab: Route.Tab) {
        val onTab = backStack.lastOrNull { it is Route.Tab } as? Route.Tab ?: Route.Home
        if (tab != onTab) tabSlideFrom = if (tabs.indexOfFirst { it.tab == tab } > tabs.indexOfFirst { it.tab == onTab }) 1 else -1
        backStack.clear()
        backStack.add(Route.Home)
        if (tab != Route.Home) backStack.add(tab)
    }

    fun openCard(cardId: String, sharedKey: String, finish: Finish? = null) = backStack.add(Route.CardDetail(cardId, sharedKey, finish))

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            AnimatedVisibility(
                visible = onTabLevel,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
            ) {
                AppNavBar(currentTab, onSelect = ::selectTab)
            }
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = onTabLevel,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                var menuOpen by remember { mutableStateOf(false) }
                val scanOptions = ScanMode.entries
                    .sortedBy { it != ScanSettings.defaultMode }
                    .reversed()
                    .map { FabAction(it.label, it.icon(), Route.Scanner(bulk = it == ScanMode.Bulk)) }
                val action = when (currentTab) {
                    Route.Collection -> FabAction("New collection", R.drawable.ic_add, Route.NewPlace)
                    Route.Decks -> FabAction("New deck", R.drawable.ic_add, Route.NewDeck)
                    else -> FabAction(
                        "Scan",
                        if (menuOpen) R.drawable.ic_close else ScanSettings.defaultMode.icon(),
                        Route.Scanner(bulk = ScanSettings.defaultMode == ScanMode.Bulk),
                        menu = scanOptions,
                    )
                }
                Box {
                    ContextFab(
                        currentTab, action,
                        onClick = { backStack.add(action.route) },
                        onLongClick = if (action.menu.isNotEmpty()) ({ menuOpen = true }) else null,
                    )
                    if (action.menu.isNotEmpty()) {
                        FabMenu(
                            open = menuOpen,
                            options = action.menu,
                            onDismiss = { menuOpen = false },
                            onClick = { option -> menuOpen = false; backStack.add(option.route) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
                    sharedTransitionScope = this,
                    transitionSpec = { tabSwitch = false; pageForward() },
                    popTransitionSpec = { tabSwitch = false; pageBack() },
                    predictivePopTransitionSpec = { tabSwitch = false; pageBack() },
                    entryProvider = entryProvider {
                        entry<Route.Home>(metadata = TabTransitions) {
                            TabPage {
                                HomeScreen(
                                    state = homeState(),
                                    onCardClick = { card, key, finish -> openCard(card.id, key, finish) },
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                    onOpenCollection = { selectTab(Route.Collection) },
                                    onOpenDecks = { selectTab(Route.Decks) },
                                    onLifeCounter = { backStack.add(Route.LifeSetup) },
                                    contentPadding = padding,
                                )
                            }
                        }
                        entry<Route.Collection>(metadata = TabTransitions) {
                            TabPage {
                                CollectionScreen(
                                    state = collectionState(),
                                    onContainerClick = { backStack.add(Route.Container(it.id)) },
                                    contentPadding = padding,
                                    onSearch = { selectTab(Route.Search) },
                                )
                            }
                        }
                        entry<Route.Decks>(metadata = TabTransitions) {
                            TabPage {
                                DecksScreen(
                                    decks = DeckStore.decks.map { summarize(it, CollectionStore::ownedQuantity) },
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                    contentPadding = padding,
                                )
                            }
                        }
                        entry<Route.Search>(metadata = TabTransitions) {
                            TabPage {
                                SearchScreen(
                                    owned = CollectionStore.ownedPrintings.sortedWith(compareBy({ it.card.name }, { it.finish })),
                                    ownedQuantity = CollectionStore::ownedQuantity,
                                    onCardClick = { card, key, finish -> openCard(card.id, key, finish) },
                                    contentPadding = padding,
                                )
                            }
                        }
                        entry<Route.User>(metadata = TabTransitions) {
                            TabPage {
                                UserScreen(
                                    contentPadding = padding,
                                    onSettingsClick = { backStack.add(Route.Settings) },
                                    onAboutClick = { backStack.add(Route.About) },
                                )
                            }
                        }
                        entry<Route.About> { Page { AboutScreen(onBack = { backStack.removeAt(backStack.lastIndex) }) } }
                        entry<Route.Settings> {
                            Page {
                                SettingsScreen(
                                    onBack = { backStack.removeAt(backStack.lastIndex) },
                                    onAppearanceClick = { backStack.add(Route.AppearanceSettings) },
                                    onSectionClick = { backStack.add(Route.PagesSettings(it)) },
                                    onScanningClick = { backStack.add(Route.ScanningSettings) },
                                    onPricesClick = { backStack.add(Route.PricesSettings) },
                                )
                            }
                        }
                        entry<Route.AppearanceSettings> { Page { AppearanceSettingsScreen(onBack = { backStack.removeAt(backStack.lastIndex) }) } }
                        entry<Route.PagesSettings> { route -> Page { PageSettingsScreen(route.section, onBack = { backStack.removeAt(backStack.lastIndex) }) } }
                        entry<Route.ScanningSettings> { Page { ScanSettingsScreen(onBack = { backStack.removeAt(backStack.lastIndex) }) } }
                        entry<Route.PricesSettings> { Page { PriceSettingsScreen(onBack = { backStack.removeAt(backStack.lastIndex) }) } }
                        entry<Route.Container> { route ->
                            val current = CollectionStore.container(route.id)
                            var shown by remember { mutableStateOf(current) }
                            if (current != null) shown = current
                            val container = shown ?: return@entry
                            Page {
                                ContainerScreen(
                                    container = container,
                                    copies = CollectionStore.copiesIn(route.id),
                                    onBack = { backStack.removeAt(backStack.lastIndex) },
                                    onCardClick = { card, key, finish -> openCard(card.id, key, finish) },
                                    onRename = { CollectionStore.renameContainer(route.id, it) },
                                    onDelete = {
                                        backStack.removeAt(backStack.lastIndex)
                                        CollectionStore.deleteContainer(route.id)
                                    },
                                )
                            }
                        }
                        entry<Route.DeckDetail> { route ->
                            val current = DeckStore.deckOrNull(route.id)
                            var shown by remember { mutableStateOf(current) }
                            if (current != null) shown = current
                            val deck = shown ?: return@entry
                            Page {
                                DeckScreen(
                                    summary = summarize(deck, CollectionStore::ownedQuantity),
                                    ownedQuantity = CollectionStore::ownedQuantity,
                                    onBack = { backStack.removeAt(backStack.lastIndex) },
                                    onCardClick = { card, key -> openCard(card.id, key) },
                                    onDelete = {
                                        backStack.removeAt(backStack.lastIndex)
                                        DeckStore.delete(route.id)
                                    },
                                    onOpenDeck = { backStack.add(Route.DeckDetail(it)) },
                                    onScanCards = { backStack.add(Route.Scanner(bulk = true, deckId = route.id)) },
                                )
                            }
                        }
                        entry<Route.CardDetail>(metadata = CardPageTransitions) { route ->
                            val card by produceState(CardCache.get(route.cardId), route.cardId) {
                                if (value == null) value = runCatching { CardCache.fetch(route.cardId) }.getOrNull()
                            }
                            val shownCard: Card = card ?: run {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                                return@entry
                            }
                            Page {
                                CardDetailScreen(
                                    card = CardCache.get(route.cardId) ?: shownCard,
                                    sharedKey = route.sharedKey,
                                    initialFinish = route.finish,
                                    copies = CollectionStore.copiesOf(route.cardId),
                                    containerName = { CollectionStore.container(it)?.name ?: "Unknown place" },
                                    onRemoveCopy = { CollectionStore.changeQuantity(it, -1) },
                                    onMoveFinish = { toFoil -> CollectionStore.moveFinish(route.cardId, toFoil) },
                                    onBack = { backStack.removeAt(backStack.lastIndex) },
                                    decks = DeckStore.decks.mapNotNull { d ->
                                        d.cards.firstOrNull { it.card.id == route.cardId }?.let { d to it.quantity }
                                    },
                                    onOpenDeck = { backStack.add(Route.DeckDetail(it)) },
                                )
                            }
                        }
                        entry<Route.Scanner>(metadata = ScannerTransitions) { route ->
                            Page {
                                ScannerScreen(
                                    bulk = route.bulk,
                                    deckId = route.deckId,
                                    onCardFound = { id -> openCard(id, foundCardKey(id)) },
                                    onDone = { backStack.removeAt(backStack.lastIndex) },
                                )
                            }
                        }
                        entry<Route.LifeSetup> {
                            Page {
                                LifeSetupScreen(
                                    onBack = { backStack.removeAt(backStack.lastIndex) },
                                    onStart = { pickFirst -> backStack[backStack.lastIndex] = Route.LifeCounter(pickFirst) },
                                )
                            }
                        }
                        entry<Route.LifeCounter> { route ->
                            Page {
                                LifeCounterScreen(onExit = { backStack.removeAt(backStack.lastIndex) }, pickFirstOnStart = route.pickFirst)
                            }
                        }
                        entry<Route.NewPlace> {
                            Page {
                                NewPlaceScreen(
                                    onClose = { backStack.removeAt(backStack.lastIndex) },
                                    onCreate = { name, type ->
                                        val place = CollectionStore.createContainer(name, type)
                                        backStack[backStack.lastIndex] = Route.Container(place.id)
                                    },
                                )
                            }
                        }
                        entry<Route.NewDeck> {
                            Page {
                                NewDeckScreen(
                                    onClose = { backStack.removeAt(backStack.lastIndex) },
                                    onCreate = { request ->
                                        val deck = DeckStore.create(request.name, request.format, request.status, request.tags)
                                        backStack[backStack.lastIndex] = Route.DeckDetail(deck.id)
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

private const val PAGE_MOVE_MILLIS = 320

private fun <T> pageMotion() = tween<T>(PAGE_MOVE_MILLIS, easing = FastOutSlowInEasing)

private fun pageForward(): ContentTransform =
    slideInHorizontally(pageMotion()) { it } togetherWith
        slideOutHorizontally(pageMotion()) { -it / 4 }

private fun pageBack(): ContentTransform =
    slideInHorizontally(pageMotion()) { -it / 4 } togetherWith
        slideOutHorizontally(pageMotion()) { it }

private const val SCANNER_SHRUNK_SCALE = 0.85f
private const val SCANNER_BEHIND_SCALE = 0.95f

private fun scannerOpen(): ContentTransform =
    (slideInHorizontally(pageMotion()) { it } + scaleIn(pageMotion(), initialScale = SCANNER_SHRUNK_SCALE)) togetherWith
        scaleOut(pageMotion(), targetScale = SCANNER_BEHIND_SCALE)

private fun scannerClose(direction: Int): ContentTransform =
    scaleIn(pageMotion(), initialScale = SCANNER_BEHIND_SCALE) togetherWith
        (slideOutHorizontally(pageMotion()) { direction * it } + scaleOut(pageMotion(), targetScale = SCANNER_SHRUNK_SCALE))

private val ScannerTransitions: Map<String, Any> =
    NavDisplay.transitionSpec {
        tabSwitch = false
        scannerOpen()
    } + NavDisplay.popTransitionSpec {
        tabSwitch = false
        scannerClose(1)
    } + NavDisplay.predictivePopTransitionSpec { swipeEdge ->
        tabSwitch = false
        scannerClose(if (swipeEdge == NavigationEvent.EDGE_RIGHT) -1 else 1)
    }

private val CardPageTransitions: Map<String, Any> =
    NavDisplay.transitionSpec {
        tabSwitch = false
        fadeIn(tween(CARD_FLIGHT_MILLIS, easing = CardFlightEasing)) togetherWith ExitTransition.KeepUntilTransitionsFinished
    } + NavDisplay.popTransitionSpec {
        tabSwitch = false
        EnterTransition.None togetherWith fadeOut(tween(CARD_FLIGHT_MILLIS, easing = CardFlightEasing))
    } + NavDisplay.predictivePopTransitionSpec {
        tabSwitch = false
        EnterTransition.None togetherWith fadeOut(tween(CARD_FLIGHT_MILLIS, easing = CardFlightEasing))
    }

private var tabSlideFrom = 1

private var tabSwitch = false

private const val TAB_MOVE_MILLIS = 380

private const val TAB_SHUFFLE_TILT = 8f
private const val TAB_SHUFFLE_SCALE = 0.9f

private const val TAB_SUNK_SCALE = 0.92f
private const val TAB_SUNK_ALPHA = 0.5f

private fun <T> tabMotion() = tween<T>(TAB_MOVE_MILLIS, easing = FastOutSlowInEasing)

private fun tabTransition(style: TabTransition, from: Int, back: Boolean): ContentTransform = when (style) {
    TabTransition.Shuffle ->
        (slideInHorizontally(tabMotion()) { width -> from * width } +
            scaleIn(tabMotion(), initialScale = TAB_SHUFFLE_SCALE)) togetherWith
            (slideOutHorizontally(tabMotion()) { width -> -from * width } +
                scaleOut(tabMotion(), targetScale = TAB_SHUFFLE_SCALE))
    TabTransition.Deal ->
        if (back) {
            (scaleIn(tabMotion(), initialScale = TAB_SUNK_SCALE) + fadeIn(tabMotion(), initialAlpha = TAB_SUNK_ALPHA)) togetherWith
                slideOutHorizontally(tabMotion()) { width -> width }
        } else {
            slideInHorizontally(tabMotion()) { width -> from * width } togetherWith
                (scaleOut(tabMotion(), targetScale = TAB_SUNK_SCALE) + fadeOut(tabMotion(), targetAlpha = TAB_SUNK_ALPHA))
        }
    TabTransition.Slide ->
        (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { width -> from * width / 12 } +
            fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing))) togetherWith
            (slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { width -> -from * width / 12 } +
                fadeOut(tween(90, easing = FastOutLinearInEasing)))
    TabTransition.Fade ->
        (fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing)) +
            scaleIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing), initialScale = 0.92f)) togetherWith
            fadeOut(tween(90, easing = FastOutLinearInEasing))
    TabTransition.None -> EnterTransition.None togetherWith ExitTransition.None
}

private val TabTransitions: Map<String, Any> =
    NavDisplay.transitionSpec {
        tabSwitch = true
        tabTransition(ThemeSettings.tabTransition, tabSlideFrom, back = false)
    } +
        NavDisplay.popTransitionSpec {
            tabSwitch = true
            tabSlideFrom = -1
            tabTransition(ThemeSettings.tabTransition, -1, back = true)
        } +
        NavDisplay.predictivePopTransitionSpec {
            tabSwitch = true
            tabSlideFrom = -1
            tabTransition(ThemeSettings.tabTransition, -1, back = true)
        }

@Composable
private fun TabPage(content: @Composable () -> Unit) {
    val style = ThemeSettings.tabTransition
    val cardLike = tabSwitch && (style == TabTransition.Shuffle || style == TabTransition.Deal)
    val transition = LocalNavAnimatedContentScope.current.transition
    val corner by transition.animateDp(
        transitionSpec = { tabMotion() },
        label = "tab page corners",
    ) { state -> if (state == EnterExitState.Visible || !cardLike) 0.dp else 28.dp }
    val tilt by transition.animateFloat(
        transitionSpec = { tabMotion() },
        label = "tab page tilt",
    ) { state ->
        when {
            !tabSwitch || style != TabTransition.Shuffle -> 0f
            state == EnterExitState.PreEnter -> tabSlideFrom * TAB_SHUFFLE_TILT
            state == EnterExitState.PostExit -> -tabSlideFrom * TAB_SHUFFLE_TILT
            else -> 0f
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationZ = tilt
                transformOrigin = TransformOrigin(0.5f, 1.6f)
            }
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.background)
    ) {
        WithNavScope(content)
    }
}

@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        WithNavScope(content)
    }
}

@Composable
private fun WithNavScope(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalNavAnimatedVisibilityScope provides LocalNavAnimatedContentScope.current,
        content = content,
    )
}

private data class FabAction(val label: String, @param:DrawableRes val icon: Int, val route: Route, val menu: List<FabAction> = emptyList())

@Composable
private fun ContextFab(tab: Route.Tab, action: FabAction, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val interactions = remember { MutableInteractionSource() }
    val longClick by rememberUpdatedState(onLongClick)
    val haptics = LocalHapticFeedback.current
    val longPressMillis = LocalViewConfiguration.current.longPressTimeoutMillis
    val held = remember { object { var value = false } }
    LaunchedEffect(interactions) {
        interactions.interactions.collectLatest { interaction ->
            if (interaction !is PressInteraction.Press) return@collectLatest
            held.value = false
            val onHold = longClick ?: return@collectLatest
            delay(longPressMillis)
            held.value = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onHold()
        }
    }
    val progress = remember { FrameSpring(1000f, stiffness = 380f, dampingRatio = 1f) }
    val width = remember { FrameSpring(0f, stiffness = 500f, dampingRatio = 0.72f) }
    val swap = remember { object { var index = -1; var from = 1; var current = action; var leaving: FabAction? = null } }
    val index = tabs.indexOfFirst { it.tab == tab }
    if (swap.index >= 0 && index != swap.index) swap.from = if (index > swap.index) 1 else -1
    swap.index = index
    if (action != swap.current) {
        swap.leaving = swap.current
        swap.current = action
        progress.snapTo(0f)
        progress.target = 1000f
    }
    LaunchedEffect(action) { runFrameSprings(listOf(progress, width)) }

    val leaving = swap.leaving
    val gap = with(LocalDensity.current) { 12.dp.roundToPx() }
    val endPad = with(LocalDensity.current) { 4.dp.roundToPx() }
    ExtendedFloatingActionButton(
        onClick = { if (held.value) held.value = false else onClick() },
        interactionSource = interactions,
    ) {
        Layout(
            content = {
                Box { if (leaving != null) Icon(painterResource(leaving.icon), null) }
                Box { if (leaving != null) Text(leaving.label, maxLines = 1, softWrap = false) }
                Icon(painterResource(action.icon), null)
                Text(action.label, maxLines = 1, softWrap = false)
            },
        ) { measurables, constraints ->
            val loose = Constraints(maxHeight = constraints.maxHeight)
            val (oldIcon, oldLabel, newIcon, newLabel) = measurables.map { it.measure(loose) }
            val full = newIcon.width + gap + newLabel.width + endPad
            if (width.value == 0f) width.snapTo(full.toFloat())
            width.target = full.toFloat()
            val height = maxOf(newIcon.height, newLabel.height)
            layout(width.value.roundToInt().coerceAtLeast(0), height) {
                val p = progress.value / 1000f
                val inAlpha = ((p - 0.2f) / 0.8f).coerceIn(0f, 1f)
                val outAlpha = (1f - p / 0.45f).coerceIn(0f, 1f)
                val from = swap.from
                val iconMoves = leaving != null && leaving.icon != action.icon
                fun Placeable.at(x: Int, shift: Float, fade: Float, scale: Float = 1f, turn: Float = 0f) =
                    placeWithLayer(x, (height - this.height) / 2) {
                        translationX = shift; alpha = fade; scaleX = scale; scaleY = scale; rotationZ = turn
                    }
                if (iconMoves) {
                    oldIcon.at(0, 0f, outAlpha, scale = 1f - 0.5f * p, turn = -from * 90f * p)
                    newIcon.at(0, 0f, inAlpha, scale = 0.5f + 0.5f * p, turn = from * 90f * (1 - p))
                } else {
                    newIcon.at(0, 0f, 1f)
                }
                val labelX = newIcon.width + gap
                oldLabel.at(labelX, 0f, outAlpha)
                newLabel.at(labelX, 0f, inAlpha)
            }
        }
    }
}


@Composable
private fun FabMenu(open: Boolean, options: List<FabAction>, onDismiss: () -> Unit, onClick: (FabAction) -> Unit) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = open
    if (!visible.currentState && !visible.targetState) return
    val shadow = with(LocalDensity.current) { 6.dp.roundToPx() }
    val gap = with(LocalDensity.current) { 8.dp.roundToPx() } - shadow
    val position = remember(gap, shadow) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
                IntOffset(anchorBounds.right - popupContentSize.width + shadow, anchorBounds.top - popupContentSize.height - gap)
        }
    }
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Column(horizontalAlignment = Alignment.End) {
            options.forEachIndexed { i, option ->
                val delay = (options.size - 1 - i) * 40
                AnimatedVisibility(
                    visibleState = visible,
                    enter = fadeIn(tween(160, delay)) +
                        scaleIn(tween(220, delay), initialScale = 0.6f, transformOrigin = TransformOrigin(1f, 1f)) +
                        slideInVertically(tween(220, delay)) { it / 2 },
                    exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f, transformOrigin = TransformOrigin(1f, 1f)),
                ) {
                    Surface(
                        onClick = { onClick(option) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shadowElevation = 3.dp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Row(
                            Modifier.height(56.dp).padding(start = 16.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(painterResource(option.icon), null)
                            Text(option.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

private val NavPillWidth = 56.dp
private val NavPillHeight = 32.dp

private class FrameSpring(initial: Float, private val stiffness: Float, dampingRatio: Float) {
    private val damping = 2f * dampingRatio * kotlin.math.sqrt(stiffness)
    var value by mutableFloatStateOf(initial)
    var target = initial
    private var velocity = 0f
    var stiffnessScale = 1f

    val settled get() = kotlin.math.abs(target - value) < 0.5f && kotlin.math.abs(velocity) < 0.5f

    fun snapTo(v: Float) { value = v; target = v; velocity = 0f }

    fun step(dt: Float) {
        val k = stiffness * stiffnessScale
        val c = damping * kotlin.math.sqrt(stiffnessScale)
        velocity += (k * (target - value) - c * velocity) * dt
        value += velocity * dt
    }
}

private suspend fun runFrameSprings(springs: List<FrameSpring>) {
    var last = -1L
    while (springs.any { !it.settled }) {
        withFrameNanos { now ->
            val dt = if (last < 0) 1f / 60f else ((now - last) / 1e9f).coerceAtMost(1f / 60f)
            last = now
            springs.forEach { it.step(dt) }
        }
    }
    springs.forEach { it.snapTo(it.target) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppNavBar(current: Route.Tab, onSelect: (Route.Tab) -> Unit) {
    val density = LocalDensity.current
    val itemColors = ShortNavigationBarItemDefaults.colors()
    val pillColor = itemColors.selectedIndicatorColor
    val colors = itemColors.copy(selectedIndicatorColor = Color.Transparent)

    var barOrigin by remember { mutableStateOf(Offset.Zero) }
    val iconCenters = remember { mutableStateMapOf<Route.Tab, Offset>() }
    val target = iconCenters[current]?.let { it - barOrigin }

    val left = remember { FrameSpring(0f, stiffness = 900f, dampingRatio = 0.8f) }
    val right = remember { FrameSpring(0f, stiffness = 900f, dampingRatio = 0.8f) }
    val bounces = remember { tabs.associate { it.tab to FrameSpring(1f, stiffness = 450f, dampingRatio = 0.35f) } }
    var centerY by remember { mutableFloatStateOf(0f) }
    var placed by remember { mutableStateOf(false) }

    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        val half = with(density) { NavPillWidth.toPx() } / 2f
        centerY = target.y
        if (!placed) {
            left.snapTo(target.x - half)
            right.snapTo(target.x + half)
            placed = true
            return@LaunchedEffect
        }
        val goingRight = target.x - half > left.target
        left.stiffnessScale = if (goingRight) 0.29f else 1f
        right.stiffnessScale = if (goingRight) 1f else 0.29f
        left.target = target.x - half
        right.target = target.x + half
        bounces.getValue(current).apply { value = 0.78f; this.target = 1f }
        runFrameSprings(listOf(left, right, bounces.getValue(current)))
    }

    Box(
        Modifier
            .fillMaxWidth()
            .background(ShortNavigationBarDefaults.containerColor)
            .onGloballyPositioned { barOrigin = it.positionInWindow() }
            .drawBehind {
                if (!placed) return@drawBehind
                val h = NavPillHeight.toPx()
                drawRoundRect(
                    pillColor,
                    topLeft = Offset(left.value, centerY - h / 2f),
                    size = Size(right.value - left.value, h),
                    cornerRadius = CornerRadius(h / 2f),
                )
            }
    ) {
        CompositionLocalProvider(LocalRippleConfiguration provides null) {
            ShortNavigationBar(containerColor = Color.Transparent) {
                tabs.forEach { item ->
                    val selected = item.tab == current
                    val bounce = bounces.getValue(item.tab)
                    ShortNavigationBarItem(
                        selected = selected,
                        onClick = { onSelect(item.tab) },
                        colors = colors,
                        icon = {
                            Icon(
                                painterResource(if (selected) item.selectedIcon else item.icon),
                                null,
                                Modifier
                                    .graphicsLayer {
                                        scaleX = bounce.value
                                        scaleY = bounce.value
                                    }
                                    .onGloballyPositioned {
                                        iconCenters[item.tab] = it.localToWindow(Offset(it.size.width / 2f, it.size.height / 2f))
                                    },
                            )
                        },
                        label = { Text(item.label) },
                    )
                }
            }
        }
    }
}
