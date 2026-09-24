package com.example.mtg.ui.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import com.example.mtg.R
import com.example.mtg.data.CardCache
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Finish
import com.example.mtg.data.settings.TabTransition
import com.example.mtg.data.settings.ThemeSettings
import com.example.mtg.scanner.ScannerScreen
import com.example.mtg.ui.card.CardDetailScreen
import com.example.mtg.ui.collection.CollectionScreen
import com.example.mtg.ui.collection.ContainerScreen
import com.example.mtg.ui.collection.NewPlaceScreen
import com.example.mtg.ui.collection.collectionState
import com.example.mtg.ui.components.LocalNavAnimatedVisibilityScope
import com.example.mtg.ui.components.LocalSharedTransitionScope
import com.example.mtg.ui.decks.DeckScreen
import com.example.mtg.ui.decks.DecksScreen
import com.example.mtg.ui.decks.NewDeckScreen
import com.example.mtg.ui.decks.summarize
import com.example.mtg.ui.home.HomeScreen
import com.example.mtg.ui.home.homeState
import com.example.mtg.ui.life.LifeCounterScreen
import com.example.mtg.ui.life.LifeSetupScreen
import com.example.mtg.ui.search.SearchScreen
import com.example.mtg.ui.settings.PageSettingsScreen
import com.example.mtg.ui.settings.PriceSettingsScreen
import com.example.mtg.ui.settings.ScanSettingsScreen
import com.example.mtg.ui.settings.SettingsScreen
import com.example.mtg.ui.user.AboutScreen
import com.example.mtg.ui.user.UserScreen
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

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
    data class CardDetail(val cardId: String, val sharedKey: String, val finish: Finish? = null) : Route
    data class DeckDetail(val id: String) : Route
    data object Scanner : Route
    data object NewDeck : Route
    data object NewPlace : Route
    data object Settings : Route
    data object PagesSettings : Route
    data object ScanningSettings : Route
    data object PriceSettings : Route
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

    fun openCard(cardId: String, sharedKey: String, finish: Finish? = null) = backStack.add(Route.CardDetail(cardId, sharedKey, finish))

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
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = current is Route.Tab,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                val action = when (currentTab) {
                    Route.Collection -> FabAction("New collection", R.drawable.ic_add, Route.NewPlace)
                    Route.Decks -> FabAction("New deck", R.drawable.ic_add, Route.NewDeck)
                    else -> FabAction("Scan", R.drawable.ic_document_scanner, Route.Scanner)
                }
                ContextFab(currentTab, action, onClick = { backStack.add(action.route) })
            }
        },
    ) { padding ->
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { back() },
                    modifier = Modifier.padding(padding),
                    transitionSpec = { tabSwitch = false; pageForward() },
                    popTransitionSpec = { tabSwitch = false; pageBack() },
                    predictivePopTransitionSpec = { tabSwitch = false; pageBack() },
                    entryProvider = entryProvider {
                        entry<Route.Home>(metadata = TabTransitions) {
                            TabPage {
                                HomeScreen(
                                    state = homeState(),
                                    onCardClick = { card, key, finish -> openCard(card.id, key, finish) },
                                    onOpenCollection = { selectTab(Route.Collection) },
                                    onOpenDecks = { selectTab(Route.Decks) },
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                    onLifeCounter = { backStack.add(Route.LifeSetup) },
                                )
                            }
                        }
                        entry<Route.Collection>(metadata = TabTransitions) {
                            TabPage {
                                CollectionScreen(
                                    state = collectionState(),
                                    onContainerClick = { backStack.add(Route.Container(it.id)) },
                                    onSearch = { selectTab(Route.Search) },
                                )
                            }
                        }
                        entry<Route.Search>(metadata = TabTransitions) {
                            TabPage { SearchScreen(onCardClick = { card, key -> openCard(card.id, key) }) }
                        }
                        entry<Route.Decks>(metadata = TabTransitions) {
                            TabPage {
                                DecksScreen(
                                    decks = DeckStore.decks.map { summarize(it, CollectionStore::ownedQuantity) },
                                    onDeckClick = { backStack.add(Route.DeckDetail(it.id)) },
                                )
                            }
                        }
                        entry<Route.User>(metadata = TabTransitions) {
                            TabPage {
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
                            val current = CollectionStore.container(route.id)
                            var shown by remember { mutableStateOf(current) }
                            if (current != null) shown = current
                            val container = shown ?: return@entry
                            Page {
                                ContainerScreen(
                                    container = container,
                                    copies = CollectionStore.copiesIn(route.id),
                                    onBack = { back() },
                                    onCardClick = { card, key, finish -> openCard(card.id, key, finish) },
                                    onRename = { CollectionStore.renameContainer(route.id, it) },
                                    onDelete = {
                                        back()
                                        CollectionStore.deleteContainer(route.id)
                                    },
                                )
                            }
                        }
                        entry<Route.NewDeck> {
                            Page {
                                NewDeckScreen(
                                    onClose = { back() },
                                    onCreate = { request ->
                                        val deck = DeckStore.create(request.name, request.format, request.status, request.tags)
                                        backStack[backStack.lastIndex] = Route.DeckDetail(deck.id)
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
                                    onBack = { back() },
                                    onCardClick = { card, key -> openCard(card.id, key) },
                                    onDelete = {
                                        back()
                                        DeckStore.delete(route.id)
                                    },
                                    onOpenDeck = { backStack.add(Route.DeckDetail(it)) },
                                    onScanCards = { backStack.add(Route.Scanner) },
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
                                LifeCounterScreen(onExit = { back() }, pickFirstOnStart = route.pickFirst)
                            }
                        }
                        entry<Route.Scanner> { Page { Box(Modifier.statusBarsPadding()) { ScannerScreen() } } }
                        entry<Route.Settings> {
                            Page { SettingsScreen(onBack = { back() }, onPages = { backStack.add(Route.PagesSettings) }, onScanning = { backStack.add(Route.ScanningSettings) }, onPrices = { backStack.add(Route.PriceSettings) }) }
                        }
                        entry<Route.PagesSettings> { Page { PageSettingsScreen(onBack = { back() }) } }
                        entry<Route.ScanningSettings> { Page { ScanSettingsScreen(onBack = { back() }) } }
                        entry<Route.PriceSettings> { Page { PriceSettingsScreen(onBack = { back() }) } }
                        entry<Route.About> { Page { AboutScreen(onBack = { back() }) } }
                        entry<Route.CardDetail>(metadata = CardPageTransitions) { route ->
                            // after process death only the id survives, so the card may have to be fetched again
                            val card by produceState(CardCache.get(route.cardId), route.cardId) {
                                if (value == null) value = runCatching { CardCache.fetch(route.cardId) }.getOrNull()
                            }
                            Page { card?.let { CardDetailScreen(it, sharedKey = route.sharedKey, onBack = { back() }, initialFinish = route.finish) } }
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
        tabSwitch = false
        fadeIn(tween(300)) togetherWith ExitTransition.KeepUntilTransitionsFinished
    } + NavDisplay.popTransitionSpec {
        tabSwitch = false
        EnterTransition.None togetherWith fadeOut(tween(300))
    } + NavDisplay.predictivePopTransitionSpec {
        tabSwitch = false
        EnterTransition.None togetherWith fadeOut(tween(300))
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

// pages get a background so the one sliding over doesn't show the one below through it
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

// TODO: long press for a menu with more actions?
private data class FabAction(val label: String, @param:DrawableRes val icon: Int, val route: Route)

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
