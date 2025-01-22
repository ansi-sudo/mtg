package com.example.mtg.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.CardCache
import com.example.mtg.data.model.Card
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Scryfall pages are 175 cards. The next page loads when the grid gets near the end.
class SearchViewModel : ViewModel() {
    private val client = ScryfallClient()
    private var job: Job? = null
    private var page = 1
    private var hasMore = false

    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Card>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun onQueryChange(value: String) {
        query = value
        job?.cancel()
        loadingMore = false
        if (value.isBlank()) {
            results = emptyList()
            return
        }
        job = viewModelScope.launch {
            delay(350) // debounce typing
            loading = true
            error = null
            runCatching { client.search(value) }
                .onSuccess { result ->
                    result.cards.forEach(CardCache::remember)
                    results = result.cards
                    page = 1
                    hasMore = result.hasMore
                }
                .onFailure { error = it.message }
            loading = false
        }
    }

    fun loadMore() {
        if (!hasMore || loadingMore || loading) return
        val q = query
        loadingMore = true
        job = viewModelScope.launch {
            runCatching { client.search(q, page + 1) }
                .onSuccess { result ->
                    result.cards.forEach(CardCache::remember)
                    results = (results + result.cards).distinctBy { it.id }
                    page++
                    hasMore = result.hasMore
                }
            loadingMore = false
        }
    }
}
