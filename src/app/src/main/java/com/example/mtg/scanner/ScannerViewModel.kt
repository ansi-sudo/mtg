package com.example.mtg.scanner

import com.example.mtg.data.model.Finish
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface ScanStatus {
    data object Searching : ScanStatus
    data object LookingUp : ScanStatus
    data object MatchingArt : ScanStatus
    data class Added(val card: ScryfallCard, val exactPrinting: Boolean) : ScanStatus
    data class Found(val card: ScryfallCard) : ScanStatus
    data object NotFound : ScanStatus
    data class Error(val message: String) : ScanStatus
}

data class SessionEntry(
    val card: ScryfallCard,
    val quantity: Int,
    val exactPrinting: Boolean,
    val foil: Boolean = false,
) {
    val key: String get() = if (foil) "${card.id}:foil" else card.id
    val unitPrice: Double?
        get() = card.card.price(if (foil) Finish.Foil else Finish.NonFoil) ?: card.card.price(if (foil) Finish.NonFoil else Finish.Foil)
}

data class ScannerUiState(
    val status: ScanStatus = ScanStatus.Searching,
    val session: List<SessionEntry> = emptyList(),
    val torchOn: Boolean = false,
    val foilMode: Boolean = false,
) {
    val cardCount: Int get() = session.sumOf { it.quantity }
    val totalValue: Double get() = session.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
}

enum class ScanEvent { Added, Failed }

class ScannerViewModel(
    private val scryfall: ScryfallClient = ScryfallClient(),
) : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    private val _events = Channel<ScanEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    var lookUpOnly = false

    private val _found = Channel<ScryfallCard>(Channel.BUFFERED)
    val found = _found.receiveAsFlow()

    fun resetStatus() = _state.update { if (lookupJob?.isActive == true) it else it.copy(status = ScanStatus.Searching) }

    private var candidateKey: String? = null
    private var candidateHits = 0
    private var lastReadableFrameAt = 0L
    private var lookupJob: Job? = null
    private val recentFailures = mutableMapOf<String, Long>()

    private var locked: ScryfallCard? = null
    private var lockedKeys = mutableSetOf<String>()

    private val artMatcher = ArtMatcher(scryfall)

    @Volatile private var artRequest: CompletableDeferred<CardFingerprint>? = null

    fun wantsArt(): Boolean = artRequest?.isActive == true

    fun onFrame(lines: List<OcrLine>, art: CardFingerprint? = null) {
        if (art != null) artRequest?.complete(art)
        val now = SystemClock.elapsedRealtime()
        val text = CardTextParser.parse(lines)
        val key = text.lookupKey?.takeIf { CardTextParser.looksLikeCard(lines, text) }

        if (key == null) {
            if (now - lastReadableFrameAt > UNLOCK_AFTER_MS) unlock()
            candidateKey = null
            candidateHits = 0
            return
        }
        lastReadableFrameAt = now

        if (isLockedCard(text, key)) return
        if (lookupJob?.isActive == true) return
        recentFailures[key]?.let { failedAt -> if (now - failedAt < RETRY_FAILED_AFTER_MS) return }

        if (key == candidateKey) candidateHits++ else {
            candidateKey = key
            candidateHits = 1
        }
        if (candidateHits < REQUIRED_STABLE_FRAMES) return

        candidateKey = null
        candidateHits = 0
        artRequest = CompletableDeferred()
        lookupJob = viewModelScope.launch { lookup(text, key) }
    }

    private fun isLockedCard(text: CardText, key: String): Boolean {
        val card = locked ?: return false
        if (key in lockedKeys) return true
        val name = text.name ?: return false
        return CardTextParser.nameSimilarity(name, card.frontName) >= NAME_MATCH_THRESHOLD
    }

    private fun unlock() {
        locked = null
        lockedKeys.clear()
    }

    private suspend fun lookup(text: CardText, key: String) {
        _state.update { it.copy(status = ScanStatus.LookingUp) }
        try {
            val result = identify(text)
            if (result == null) {
                recentFailures[key] = SystemClock.elapsedRealtime()
                _state.update { it.copy(status = ScanStatus.NotFound) }
                _events.send(ScanEvent.Failed)
                return
            }
            val (card, exact) = result
            locked = card
            lockedKeys.add(key)
            if (lookUpOnly) {
                _state.update { it.copy(status = ScanStatus.Found(card)) }
                _events.send(ScanEvent.Added)
                _found.send(card)
                return
            }
            addToSession(card, exact)
            _state.update { it.copy(status = ScanStatus.Added(card, exact)) }
            _events.send(ScanEvent.Added)
        } catch (e: IOException) {
            recentFailures[key] = SystemClock.elapsedRealtime()
            _state.update { it.copy(status = ScanStatus.Error("Network error. Are you online?")) }
            _events.send(ScanEvent.Failed)
        } finally {
            artRequest?.cancel()
            artRequest = null
        }
    }

    private suspend fun identify(text: CardText): Pair<ScryfallCard, Boolean>? {
        if (text.hasCollectorInfo) {
            val byNumber = scryfall.cardBySetAndNumber(text.setCode!!, text.collectorNumber!!, text.language)
            val nameAgrees = text.name == null || byNumber == null ||
                CardTextParser.nameSimilarity(text.name, byNumber.frontName) >= NAME_MATCH_THRESHOLD
            if (byNumber != null && nameAgrees) return byNumber to true
        }
        val name = text.name ?: return null
        val named = scryfall.cardByFuzzyName(name) ?: return null

        val seen = withTimeoutOrNull(ART_WAIT_MS) { artRequest?.await() } ?: return named to false
        _state.update { it.copy(status = ScanStatus.MatchingArt) }
        val match = artMatcher.bestPrinting(named.name, seen, preferSet = text.setCode) ?: return named to false
        val printing = text.language?.takeIf { it != "en" }
            ?.let { scryfall.cardBySetAndNumber(match.card.setCode, match.card.collectorNumber, it) }
            ?.takeIf { it.lang == text.language }
            ?: match.card
        return printing to match.confident
    }

    private fun addToSession(card: ScryfallCard, exact: Boolean, foilOverride: Boolean? = null) = _state.update { state ->
        val foil = foilOverride ?: state.foilMode
        val existing = state.session.indexOfFirst { it.card.id == card.id && it.foil == foil }
        val session = if (existing >= 0) {
            state.session.toMutableList().apply {
                val entry = this[existing]
                removeAt(existing)
                add(0, entry.copy(quantity = entry.quantity + 1, exactPrinting = entry.exactPrinting || exact))
            }
        } else {
            listOf(SessionEntry(card, 1, exact, foil)) + state.session
        }
        state.copy(session = session)
    }

    fun changeQuantity(key: String, delta: Int) = _state.update { state ->
        state.copy(
            session = state.session.mapNotNull { entry ->
                if (entry.key != key) entry
                else entry.copy(quantity = entry.quantity + delta).takeIf { it.quantity > 0 }
            }
        )
    }

    fun addTestCards() {
        if (lookupJob?.isActive == true) return
        lookupJob = viewModelScope.launch {
            _state.update { it.copy(status = ScanStatus.LookingUp) }
            try {
                for (test in TEST_CARDS) {
                    val card = scryfall.cardBySetAndNumber(test.set, test.number, "en") ?: continue
                    repeat(test.quantity) { addToSession(card, test.exact, test.foil) }
                }
                _state.update { it.copy(status = ScanStatus.Searching) }
            } catch (e: IOException) {
                _state.update { it.copy(status = ScanStatus.Error("Network error. Are you online?")) }
            }
        }
    }

    fun clearSession() = _state.update { it.copy(session = emptyList(), status = ScanStatus.Searching) }

    private var discarded: List<SessionEntry> = emptyList()

    fun discardSession() {
        discarded = _state.value.session
        clearSession()
    }

    fun undoDiscard() {
        val restored = discarded
        discarded = emptyList()
        if (restored.isEmpty()) return
        _state.update { state ->
            val merged = restored.map { old ->
                val newer = state.session.firstOrNull { it.key == old.key } ?: return@map old
                old.copy(quantity = old.quantity + newer.quantity, exactPrinting = old.exactPrinting || newer.exactPrinting)
            }
            val restoredKeys = restored.map { it.key }.toSet()
            state.copy(session = state.session.filterNot { it.key in restoredKeys } + merged)
        }
    }

    fun switchFinish(key: String, all: Boolean) = _state.update { state ->
        val entry = state.session.firstOrNull { it.key == key } ?: return@update state
        val moved = if (all) entry.quantity else 1
        val target = entry.copy(foil = !entry.foil, quantity = moved)
        val twin = state.session.firstOrNull { it.key == target.key }
        val session = state.session.mapNotNull {
            when (it.key) {
                key -> it.copy(quantity = it.quantity - moved).takeIf { left -> left.quantity > 0 }
                target.key -> it.copy(quantity = it.quantity + moved)
                else -> it
            }
        }
        state.copy(session = if (twin == null) listOf(target) + session else session)
    }

    fun toggleFoilMode() = _state.update { it.copy(foilMode = !it.foilMode) }

    fun toggleTorch() = _state.update { it.copy(torchOn = !it.torchOn) }

    private data class TestCard(val set: String, val number: String, val quantity: Int = 1, val foil: Boolean = false, val exact: Boolean = true)

    private companion object {
        val TEST_CARDS = listOf(
            TestCard("dmu", "107"),
            TestCard("2xm", "129", quantity = 2, foil = true),
            TestCard("m10", "146", quantity = 3),
            TestCard("mh2", "138"),
            TestCard("dmu", "108", exact = false),
        )

        const val REQUIRED_STABLE_FRAMES = 2
        const val UNLOCK_AFTER_MS = 700L
        const val RETRY_FAILED_AFTER_MS = 4_000L
        const val NAME_MATCH_THRESHOLD = 0.75
        const val ART_WAIT_MS = 1_500L
    }
}
