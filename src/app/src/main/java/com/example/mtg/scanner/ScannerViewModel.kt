package com.example.mtg.scanner

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

sealed interface ScanStatus {
    data object Searching : ScanStatus
    data object LookingUp : ScanStatus
    data class Found(val card: ScryfallCard, val exactPrinting: Boolean) : ScanStatus
    data object NotFound : ScanStatus
    data class Error(val message: String) : ScanStatus
}

/*
 * Frame -> parse -> (same text in N frames in a row?) -> look it up once.
 * Waiting for a few stable frames avoids looking up half-read text while the card moves.
 * A key that failed isn't retried for a few seconds.
 */
class ScannerViewModel(
    private val scryfall: ScryfallClient = ScryfallClient(),
) : ViewModel() {

    private val _status = MutableStateFlow<ScanStatus>(ScanStatus.Searching)
    val status: StateFlow<ScanStatus> = _status.asStateFlow()

    private var candidateKey: String? = null
    private var candidateHits = 0
    private var lookupJob: Job? = null
    private var lastFoundKey: String? = null
    private val recentFailures = mutableMapOf<String, Long>()

    fun onFrame(lines: List<OcrLine>) {
        val text = CardTextParser.parse(lines)
        val key = text.lookupKey ?: return
        if (key == lastFoundKey) return
        if (lookupJob?.isActive == true) return
        val now = SystemClock.elapsedRealtime()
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
        _status.value = ScanStatus.LookingUp
        try {
            val byNumber = if (text.hasCollectorInfo) {
                scryfall.cardBySetAndNumber(text.setCode!!, text.collectorNumber!!, text.language)
            } else null
            val card = byNumber ?: text.name?.let { scryfall.cardByFuzzyName(it) }
            if (card == null) {
                recentFailures[key] = SystemClock.elapsedRealtime()
                _status.value = ScanStatus.NotFound
                return
            }
            lastFoundKey = key
            _status.value = ScanStatus.Found(card, exactPrinting = byNumber != null)
        } catch (e: IOException) {
            recentFailures[key] = SystemClock.elapsedRealtime()
            _status.value = ScanStatus.Error("Network error. Are you online?")
        }
    }

    private companion object {
        const val REQUIRED_STABLE_FRAMES = 2
        const val RETRY_FAILED_AFTER_MS = 4_000L
    }
}
