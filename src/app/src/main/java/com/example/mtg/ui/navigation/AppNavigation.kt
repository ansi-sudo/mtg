package com.example.mtg.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.example.mtg.R
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.example.mtg.data.CardCache
import com.example.mtg.data.model.Card
import com.example.mtg.ui.card.CardDetailScreen
import com.example.mtg.scanner.ScannerScreen
import com.example.mtg.data.CollectionStore
import com.example.mtg.ui.collection.CollectionScreen
import com.example.mtg.ui.home.HomeScreen
import com.example.mtg.ui.collection.NewPlaceScreen
import com.example.mtg.ui.components.LocalNavAnimatedVisibilityScope
import com.example.mtg.ui.components.LocalSharedTransitionScope
import com.example.mtg.ui.collection.ContainerScreen
import com.example.mtg.ui.decks.DeckScreen
import com.example.mtg.ui.decks.DecksScreen
import com.example.mtg.ui.decks.NewDeckScreen
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.ui.life.LifeCounterScreen
import com.example.mtg.ui.search.SearchScreen
import com.example.mtg.ui.settings.PageSettingsScreen
import com.example.mtg.ui.settings.SettingsScreen
import com.example.mtg.ui.user.AboutScreen
import com.example.mtg.ui.user.UserScreen

/*
 * Navigation:
 *   bottom bar with the main tabs (home, collection, search, decks, user)
 *   each tab keeps its own back stack (saveState/restoreState)
 * Scan will probably be a big button in the middle later.
 */

private data class Tab(val route: String, val label: String, val icon: Int, val selectedIcon: Int)

private val tabs = listOf(
    Tab("home", "Home", R.drawable.ic_home, R.drawable.ic_home_filled),
    Tab("collection", "Collection", R.drawable.ic_playing_cards, R.drawable.ic_playing_cards_filled),
    Tab("search", "Search", R.drawable.ic_search, R.drawable.ic_search_filled),
    Tab("decks", "Decks", R.drawable.ic_style, R.drawable.ic_style_filled),
    Tab("more", "User", R.drawable.ic_person, R.drawable.ic_person_filled),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    // life counter takes the whole screen, no bottom bar
    val showBar = backStack?.destination?.route !in setOf("life", "new-place")
    Scaffold(
        bottomBar = {
            if (showBar) NavigationBar {
                tabs.forEach { tab ->
                    val selected = backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(painterResource(if (selected) tab.selectedIcon else tab.icon), contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavHost(navController, startDestination = "home", modifier = Modifier.padding(padding)) {
                    val openCard: (Card, String) -> Unit = { card, key -> navController.navigate("card/${card.id}?key=$key") }
                    composable("home") {
                        WithNavScope {
                            HomeScreen(
                                onCardClick = openCard,
                                onOpenCollection = {
                                    navController.navigate("collection") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenDecks = {
                                    navController.navigate("decks") {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onDeckClick = { navController.navigate("deck/${it.id}") },
                                onLifeCounter = { navController.navigate("life") },
                            )
                        }
                    }
                    composable("collection") {
                        WithNavScope {
                            CollectionScreen(
                                onContainerClick = { navController.navigate("container/${it.id}") },
                                onCardClick = openCard,
                                onNewPlace = { navController.navigate("new-place") },
                            )
                        }
                    }
                    composable("new-place") {
                        NewPlaceScreen(
                            onClose = { navController.popBackStack() },
                            onCreate = { name, type ->
                                val place = CollectionStore.createContainer(name, type)
                                navController.navigate("container/${place.id}") { popUpTo("collection") }
                            },
                        )
                    }
                    composable("container/{id}") { entry ->
                        WithNavScope {
                            ContainerScreen(
                                containerId = entry.arguments?.getString("id").orEmpty(),
                                onCardClick = openCard,
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                    composable("search") { WithNavScope { SearchScreen(onCardClick = openCard) } }
                    composable("decks") {
                        DecksScreen(
                            onDeckClick = { navController.navigate("deck/${it.id}") },
                            onNewDeck = { navController.navigate("new-deck") },
                        )
                    }
                    composable("new-deck") {
                        NewDeckScreen(
                            onCreate = { name, format, status ->
                                val deck = DeckStore.create(name, format, status)
                                navController.navigate("deck/${deck.id}") { popUpTo("decks") }
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("deck/{id}") { entry ->
                        DeckScreen(
                            deckId = entry.arguments?.getString("id").orEmpty(),
                            onCardClick = { openCard(it, it.id) },
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable("more") {
                        UserScreen(
                            onLifeClick = { navController.navigate("life") },
                            onScanClick = { navController.navigate("scan") },
                            onSettingsClick = { navController.navigate("settings") },
                            onAboutClick = { navController.navigate("about") },
                        )
                    }
                    composable("life") { LifeCounterScreen() }
                    composable("settings") {
                        SettingsScreen(onBack = { navController.popBackStack() }, onPages = { navController.navigate("settings/pages") })
                    }
                    composable("about") { AboutScreen(onBack = { navController.popBackStack() }) }
                    composable("settings/pages") { PageSettingsScreen(onBack = { navController.popBackStack() }) }
                    composable("scan") { ScannerScreen() }
                    composable(
                        "card/{id}?key={key}",
                        arguments = listOf(
                            navArgument("id") { type = NavType.StringType },
                            navArgument("key") { type = NavType.StringType; nullable = true },
                        ),
                    ) { entry ->
                        // after process death only the id survives, so the card may have to be fetched again
                        val id = entry.arguments?.getString("id").orEmpty()
                        val key = entry.arguments?.getString("key") ?: id
                        val card by produceState(CardCache.get(id), id) { if (value == null) value = runCatching { CardCache.fetch(id) }.getOrNull() }
                        WithNavScope { card?.let { CardDetailScreen(it, sharedKey = key, onBack = { navController.popBackStack() }) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedContentScope.WithNavScope(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this, content = content)
}
