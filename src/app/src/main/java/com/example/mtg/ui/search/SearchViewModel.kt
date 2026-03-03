package com.example.mtg.ui.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.CardCache
import com.example.mtg.data.model.Card
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SearchViewModel(private val client: ScryfallClient = ScryfallClient()) : ViewModel() {
    var results by mutableStateOf<List<Card>>(emptyList())
        private set
    var total by mutableStateOf(0)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var query = ""
    private var ownedNames: Set<String>? = null
    private var page = 1
    private var hasMore = false
    private var job: Job? = null

    fun search(newQuery: String, onlyNames: Set<String>? = null) {
        val q = newQuery.trim()
        if (q == query && onlyNames == ownedNames) return
        query = q
        ownedNames = onlyNames
        job?.cancel()
        error = null
        if (q.isEmpty()) {
            results = emptyList()
            total = 0
            hasMore = false
            loading = false
            return
        }
        job = viewModelScope.launch {
            delay(350)
            if (onlyNames != null) loadOnly(q, onlyNames) else load(q, 1, replace = true)
        }
    }

    fun loadMore() {
        if (loading || !hasMore || job?.isActive == true) return
        val q = query
        job = viewModelScope.launch { load(q, page + 1, replace = false) }
    }

    private suspend fun loadOnly(q: String, names: Set<String>) {
        loading = true
        try {
            val found = mutableListOf<Card>()
            for (batch in names.sorted().chunked(NAMES_PER_QUERY)) {
                val only = batch.joinToString(" or ", "(", ")") { "!\"${it.replace("\"", "\\\"")}\"" }
                var pageNumber = 1
                while (true) {
                    val result = client.search("($q) $only", pageNumber)
                    result.cards.forEach(CardCache::remember)
                    found += result.cards
                    if (!result.hasMore) break
                    pageNumber++
                }
            }
            results = found.distinctBy { it.id }
            total = results.size
            hasMore = false
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Couldn't reach Scryfall. Are you online?"
        } finally {
            loading = false
        }
    }

    private suspend fun load(q: String, pageNumber: Int, replace: Boolean) {
        loading = true
        try {
            val result = client.search(q, pageNumber)
            result.cards.forEach(CardCache::remember)
            results = if (replace) result.cards else results + result.cards.filter { c -> results.none { it.id == c.id } }
            total = result.total
            hasMore = result.hasMore
            page = pageNumber
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "Couldn't reach Scryfall. Are you online?"
        } finally {
            loading = false
        }
    }
}

private const val NAMES_PER_QUERY = 40
