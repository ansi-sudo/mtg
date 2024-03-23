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

class SearchViewModel : ViewModel() {
    private val client = ScryfallClient()
    private var job: Job? = null

    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Card>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    fun onQueryChange(value: String) {
        query = value
        job?.cancel()
        if (value.isBlank()) {
            results = emptyList()
            return
        }
        job = viewModelScope.launch {
            delay(350) // debounce typing
            loading = true
            error = null
            runCatching { client.search(value).cards }
                .onSuccess { cards ->
                    cards.forEach(CardCache::remember)
                    results = cards
                }
                .onFailure { error = it.message }
            loading = false
        }
    }
}
