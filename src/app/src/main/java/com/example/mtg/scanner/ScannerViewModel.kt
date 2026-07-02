package com.example.mtg.scanner

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.model.Finish
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface ScanStatus {
    data object Searching : ScanStatus
    data object LookingUp : ScanStatus
    data class Added(val card: ScryfallCard, val exactPrinting: Boolean) : ScanStatus
    data object NotFound : ScanStatus
    data class Error(val message: String) : ScanStatus
}

/** A row in the scan tray: one printing, how many were scanned. */
data class SessionEntry(
    val card: ScryfallCard,
    val quantity: Int,
    val exactPrinting: Boolean,
    val foil: Boolean = false,
) {
    // foil and non-foil of the same printing are separate rows
    val key: String get() = if (foil) "${card.id}:foil" else card.id
    val unitPrice: Double?
        get() = card.card.price(if (foil) Finish.Foil else Finish.NonFoil) ?: card.card.price(if (foil) Finish.NonFoil else Finish.Foil)
}

data class ScannerUiState(
    val status: ScanStatus = ScanStatus.Searching,
    val session: List<SessionEntry> = emptyList(),
    val torchOn: Boolean = false,
    /** Foil can't be seen reliably by the camera, so it's a switch: new scans are foil while it's on. */
    val foilMode: Boolean = false,
) {
    val cardCount: Int get() = session.sumOf { it.quantity }
    val totalValue: Double get() = session.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
}

/*
 * Frame -> parse -> (same text in N frames in a row?) -> look it up once -> add to the tray.
 *
 * Waiting for a few stable frames avoids looking up half-read text while the card moves.
 * After a card is added, the same card is ignored until the frame shows something else,
 * so holding a card still doesn't add it 10 times. To add a second copy: move it out and back in.
 * A key that failed isn't retried for a few seconds.
 */
enum class ScanEvent { Added, Failed }

class ScannerViewModel(
    private val scryfall: ScryfallClient = ScryfallClient(),
) : ViewModel() {

    private val _state = MutableStateFlow(ScannerUiState())
    private val _events = Channel<ScanEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    private var candidateKey: String? = null
    private var candidateHits = 0
    private var lookupJob: Job? = null
    private var lockedKey: String? = null
    private var lastReadableFrameAt = 0L
    private val recentFailures = mutableMapOf<String, Long>()

    fun onFrame(lines: List<OcrLine>) {
        val now = SystemClock.elapsedRealtime()
        val text = CardTextParser.parse(lines)
        val key = text.lookupKey?.takeIf { CardTextParser.looksLikeCard(lines, text) }
        if (key == null) {
            // nothing readable for a moment = card was taken away
            if (now - lastReadableFrameAt > UNLOCK_AFTER_MS) lockedKey = null
            return
        }
        lastReadableFrameAt = now
        if (key == lockedKey) return
        if (lookupJob?.isActive == true) return
        recentFailures[key]?.let { failedAt -> if (now - failedAt < RETRY_FAILED_AFTER_MS) return }

        if (key == candidateKey) candidateHits++ else {
            candidateKey = key
            candidateHits = 1
        }
        if (candidateHits < REQUIRED_STABLE_FRAMES) return
        candidateKey = null
        candidateHits = 0
        lookupJob = viewModelScope.launch { lookup(text, key) }
    }

    private suspend fun lookup(text: CardText, key: String) {
        _state.update { it.copy(status = ScanStatus.LookingUp) }
        try {
            // a misread number can hit a real but different card, so the name has to agree
            val byNumber = if (text.hasCollectorInfo) {
                scryfall.cardBySetAndNumber(text.setCode!!, text.collectorNumber!!, text.language)
                    ?.takeIf { found ->
                        text.name == null || CardTextParser.nameSimilarity(text.name, found.frontName) >= NAME_MATCH_THRESHOLD
                    }
            } else null
            val card = byNumber ?: text.name?.let { scryfall.cardByFuzzyName(it) }
            if (card == null) {
                recentFailures[key] = SystemClock.elapsedRealtime()
                _state.update { it.copy(status = ScanStatus.NotFound) }
                _events.send(ScanEvent.Failed)
                return
            }
            lockedKey = key
            addToSession(card, exact = byNumber != null)
            _events.send(ScanEvent.Added)
            _state.update { it.copy(status = ScanStatus.Added(card, byNumber != null)) }
        } catch (e: IOException) {
            recentFailures[key] = SystemClock.elapsedRealtime()
            _state.update { it.copy(status = ScanStatus.Error("Network error. Are you online?")) }
            _events.send(ScanEvent.Failed)
        }
    }

    // newest on top; scanning a card again moves it up and counts it
    private fun addToSession(card: ScryfallCard, exact: Boolean) = _state.update { state ->
        val foil = state.foilMode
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

    fun toggleFoilMode() = _state.update { it.copy(foilMode = !it.foilMode) }

    fun toggleTorch() = _state.update { it.copy(torchOn = !it.torchOn) }

    fun clearSession() = _state.update { it.copy(session = emptyList(), status = ScanStatus.Searching) }

    private companion object {
        const val REQUIRED_STABLE_FRAMES = 2
        const val RETRY_FAILED_AFTER_MS = 4_000L
        const val UNLOCK_AFTER_MS = 1_200L
        const val NAME_MATCH_THRESHOLD = 0.6
    }
}
