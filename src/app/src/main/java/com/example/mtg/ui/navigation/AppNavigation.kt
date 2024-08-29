package com.example.mtg.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.mtg.data.CardCache
import com.example.mtg.ui.card.CardDetailScreen
import com.example.mtg.scanner.ScannerScreen
import com.example.mtg.ui.collection.CollectionScreen
import com.example.mtg.ui.collection.ContainerScreen
import com.example.mtg.ui.decks.DeckScreen
import com.example.mtg.ui.decks.DecksScreen
import com.example.mtg.ui.life.LifeCounterScreen
import com.example.mtg.ui.search.SearchScreen

/*
 * Navigation:
 *   bottom bar with the main tabs (collection, search, decks, more)
 *   each tab keeps its own back stack (saveState/restoreState)
 * Scan will probably be a big button in the middle later.
 */

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("collection", "Collection", Icons.Filled.Home),
    Tab("search", "Search", Icons.Filled.Search),
    Tab("decks", "Decks", Icons.Filled.List),
    Tab("more", "More", Icons.Filled.Person),
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    // life counter takes the whole screen, no bottom bar
    val showBar = backStack?.destination?.route != "life"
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
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController, startDestination = "collection", modifier = Modifier.padding(padding)) {
            composable("collection") {
                CollectionScreen(onContainerClick = { navController.navigate("container/${it.id}") })
            }
            composable("container/{id}") { entry ->
                ContainerScreen(
                    containerId = entry.arguments?.getString("id").orEmpty(),
                    onCardClick = { navController.navigate("card/${it.id}") },
                    onBack = { navController.popBackStack() },
                )
            }
            composable("search") { SearchScreen(onCardClick = { navController.navigate("card/${it.id}") }) }
            composable("decks") { DecksScreen(onDeckClick = { navController.navigate("deck/${it.id}") }) }
            composable("deck/{id}") { entry ->
                DeckScreen(
                    deckId = entry.arguments?.getString("id").orEmpty(),
                    onCardClick = { navController.navigate("card/${it.id}") },
                    onBack = { navController.popBackStack() },
                )
            }
            composable("more") {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Button(onClick = { navController.navigate("life") }) { Text("Life counter") }
                        Button(onClick = { navController.navigate("scan") }) { Text("Scanner (test)") }
                    }
                }
            }
            composable("life") { LifeCounterScreen() }
            composable("scan") { ScannerScreen() }
            composable("card/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                // after process death only the id survives, so the card may have to be fetched again
                val id = entry.arguments?.getString("id").orEmpty()
                val card by produceState(CardCache.get(id), id) { if (value == null) value = runCatching { CardCache.fetch(id) }.getOrNull() }
                card?.let { CardDetailScreen(it, onBack = { navController.popBackStack() }) }
            }
        }
    }
}
