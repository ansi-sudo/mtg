package com.example.mtg.scanner

import com.example.mtg.data.model.Finish
import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

sealed interface ScanStatus {
    data object Searching : ScanStatus
    data object Captured : ScanStatus
    data object CutOff : ScanStatus
    data object Waiting : ScanStatus
    data class Added(val card: ScryfallCard, val exactPrinting: Boolean) : ScanStatus
    data class Found(val card: ScryfallCard) : ScanStatus
    data class Missed(val name: String?) : ScanStatus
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
    val choices: List<Choice> = emptyList(),
    val torchOn: Boolean = false,
    val foilMode: Boolean = false,
) {
    val cardCount: Int get() = session.sumOf { it.quantity }
    val totalValue: Double get() = session.sumOf { (it.unitPrice ?: 0.0) * it.quantity }
}

data class Choice(val id: Int, val cards: List<ScryfallCard>, val foil: Boolean)

enum class ScanEvent { Captured, Added, Failed }

class ScannerViewModel(app: Application) : AndroidViewModel(app) {

    private val scryfall = ScryfallClient()

    private val _state = MutableStateFlow(ScannerUiState())
    val state: StateFlow<ScannerUiState> = _state.asStateFlow()

    private val _events = Channel<ScanEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    var lookUpOnly = false

    private val _found = Channel<ScryfallCard>(Channel.BUFFERED)
    val found = _found.receiveAsFlow()

    private val reader = CardReader()
    private val identifier = CardIdentifier(scryfall)

    private val darkroom = Dispatchers.Default.limitedParallelism(1)

    private val watch = CardWatch()
    private val shots = mutableMapOf<Shot, Job>()

    private var current: Shot? = null
    private var checking: Job? = null

    private var previous: Shot? = null

    private var lastLines: List<OcrLine> = emptyList()
    private var stillSince = 0L
    private var cutOffFrames = 0
    private var otherFrames = 0
    private var otherKey: String? = null

    private var foundOne = false
    private var choiceIds = 0

    fun resetStatus() {
        foundOne = false
        _state.update { it.copy(status = ScanStatus.Searching) }
    }

    fun cancelShots() {
        shots.values.toList().forEach { it.cancel() }
        _state.update { it.copy(choices = emptyList()) }
    }

    fun onFrame(snapshot: Snapshot?) {
        if (foundOne || _state.value.choices.isNotEmpty()) {
            snapshot?.recycle()
            return
        }
        when (watch.see(snapshot?.text, SystemClock.elapsedRealtime())) {
            CardWatch.Seen.Gone -> {
                leave()
                previous = null
                settleIn()
                if (_state.value.status == ScanStatus.CutOff) _state.update { it.copy(status = ScanStatus.Searching) }
            }
            CardWatch.Seen.Unclear -> snapshot?.recycle()
            CardWatch.Seen.NewCard -> if (snapshot != null) {
                previous = current ?: previous
                leave()
                settleIn()
                takeWhenReady(snapshot)
            }
            CardWatch.Seen.SameCard -> if (snapshot != null) {
                val shot = current
                when {
                    shot == null -> takeWhenReady(snapshot)
                    snapshot.framing == Framing.CutOff -> snapshot.recycle()
                    shot.done || shot.landLook != null -> checkForNext(shot, snapshot)
                    else -> shot.offer(snapshot)
                }
                if (shot != null) announce(shot)
            }
        }
    }

    private fun leave() {
        current?.close()
        current = null
        otherFrames = 0
        otherKey = null
    }

    private fun settleIn() {
        lastLines = emptyList()
        cutOffFrames = 0
    }

    private fun takeWhenReady(snapshot: Snapshot) {
        val now = SystemClock.elapsedRealtime()
        val still = CardFraming.isStill(lastLines, snapshot.lines)
        if (!still) stillSince = now
        lastLines = snapshot.lines
        cutOffFrames = if (snapshot.framing == Framing.CutOff) cutOffFrames + 1 else 0
        val ready = when (snapshot.framing) {
            Framing.Whole -> still
            Framing.Unclear -> still && now - stillSince >= UNCLEAR_STILL_MS
            Framing.CutOff -> false
        }
        if (ready) return take(snapshot)
        snapshot.recycle()
        if (cutOffFrames == CUT_OFF_FRAMES) _state.update { it.copy(status = ScanStatus.CutOff) }
    }

    private fun take(snapshot: Snapshot) {
        val before = previous
        previous = null
        settleIn()
        if (_state.value.status == ScanStatus.CutOff) _state.update { it.copy(status = ScanStatus.Searching) }
        val shot = Shot(foil = _state.value.foilMode, before = before)
        before?.after = shot
        current = shot
        shot.offer(snapshot)
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) { workOut(shot) }
        shots[shot] = job
        job.invokeOnCompletion {
            shot.discard()
            shots.remove(shot)
        }
        job.start()
    }

    private fun announce(shot: Shot) {
        if (!shot.done && !shot.announced && (shot.frames >= ANNOUNCE_FRAMES || shot.landLook != null) && SystemClock.elapsedRealtime() - shot.since >= ANNOUNCE_AFTER_MS) {
            shot.announced = true
            _state.update { it.copy(status = ScanStatus.Captured) }
            _events.trySend(ScanEvent.Captured)
        }
    }

    private suspend fun workOut(shot: Shot) {
        try {
            var found: Identified.One? = null
            while (found == null) {
                val snapshot = shot.next() ?: break
                found = try { develop(shot, snapshot) } finally { snapshot.recycle() }
            }
            found = found ?: lastLook(shot)
            shot.done = true
            if (found != null) finish(shot, found) else giveUp(shot)
        } catch (e: IOException) {
            shot.done = true
            retryLater(shot)
            _state.update { it.copy(status = ScanStatus.Error("Network error. Are you online?")) }
            _events.send(ScanEvent.Failed)
        } finally {
            settle(shot)
        }
    }

    private fun settle(shot: Shot) = _state.update { state ->
        val pending = state.status == ScanStatus.Captured || state.status == ScanStatus.Waiting
        if (pending && shots.keys.none { it !== shot && !it.done && it.announced }) state.copy(status = ScanStatus.Searching) else state
    }

    private suspend fun develop(shot: Shot, snapshot: Snapshot): Identified.One? {
        val evidence = shot.evidence
        val pack = landPack()
        val name = snapshot.text.name?.takeIf { pack != null && pack.printings(it).isNotEmpty() }
        val scores = if (name == null) null else withContext(darkroom) {
            pack!!.match(name, snapshot.picture, snapshot.guide, CardTextParser.findTypeLine(snapshot.lines)?.y)
        }
        if (scores != null) {
            evidence.add(scores)
            shot.deadline = shot.since + LAND_LOOKING_MS
            evidence.add(snapshot.text)
            landFound(pack!!, shot, moreToCome = true)?.let { return it }
        }
        val lines = withContext(darkroom) { reader.withFooter(snapshot.lines, snapshot.picture, snapshot.guide) }
        evidence.add(CardTextParser.parse(lines))
        if (scores != null) {
            landFound(pack!!, shot, moreToCome = true)?.let { return it }
            val unknown = LandChooser.decide(pack.printings(scores.name), evidence.landScores, evidence.reads) == LandVerdict.Unknown
            if (!unknown || (shot.open && evidence.landScores.size < LAND_FRAMES_UNKNOWN)) return null
        }
        withContext(darkroom) {
            evidence.add(reader.picture(snapshot.picture, snapshot.guide))
            val typeLine = CardTextParser.findTypeLine(lines)?.y
            if (typeLine != null) Badges.get(getApplication())?.let { evidence.add(it.match(snapshot.picture, snapshot.guide, typeLine)) }
        }
        val keepReading = shot.askedAt == null && shot.open && SystemClock.elapsedRealtime() < shot.deadline
        return if (keepReading && !evidence.sighting().isCertain) null else ask(shot)
    }

    private suspend fun ask(shot: Shot): Identified.One? {
        val now = SystemClock.elapsedRealtime()
        val until = (shot.askedAt ?: now.also { shot.askedAt = it }) + ASKING_MS
        shot.deadline = until
        var likely = shot.leftover
        val asking = viewModelScope.async(SupervisorJob()) {
            persistently { identifier.identify(shot.evidence.sighting()) { likely = it } }
        }
        try {
            val result = withTimeoutOrNull((until - now).coerceAtLeast(1)) { asking.await() } ?: if (likely.isEmpty()) {
                if (shot.announced) _state.update { it.copy(status = ScanStatus.Waiting) }
                asking.await()
            } else {
                shot.deadline = 0
                likely.singleOrNull()?.let { Identified.One(it, exact = false) } ?: Identified.Several(likely.take(MAX_CHOICES))
            }
            shot.leftover = (result as? Identified.Several)?.cards?.take(MAX_CHOICES) ?: shot.leftover
            return result as? Identified.One
        } finally {
            asking.cancel()
        }
    }

    private suspend fun lastLook(shot: Shot): Identified.One? {
        if (shot.leftover.isNotEmpty()) return null
        val pack = landPack()
        val scores = shot.evidence.landScores.lastOrNull()
        if (pack == null || scores == null) {
            return if (shot.askedAt == null && shot.evidence.reads.isNotEmpty()) ask(shot) else null
        }
        landFound(pack, shot, moreToCome = false)?.let { return it }
        val verdict = LandChooser.decide(pack.printings(scores.name), shot.evidence.landScores, shot.evidence.reads, moreToCome = false)
        if (verdict is LandVerdict.Unsure) shot.leftover = persistently { scryfall.scannedByIds(verdict.printings.map { it.id }) }
        return null
    }

    private suspend fun landFound(pack: LandPack, shot: Shot, moreToCome: Boolean): Identified.One? {
        val scores = shot.evidence.landScores
        val verdict = LandChooser.decide(pack.printings(scores.last().name), scores, shot.evidence.reads, moreToCome = moreToCome)
        if (verdict !is LandVerdict.Sure) return null
        shot.landLook = LandChooser.lookOf(verdict.printing)
        val lang = shot.evidence.best().language ?: "en"
        val key = "${verdict.printing.id}/$lang"
        val card = landCards[key]
            ?: persistently { scryfall.cardBySetAndNumber(verdict.printing.setCode, verdict.printing.collectorNumber, lang) }?.also { landCards[key] = it }
        if (card == null) {
            shot.landLook = null
            return null
        }
        return Identified.One(card, verdict.exact)
    }

    private suspend fun landPack(): LandPack? = LandPack.current ?: withContext(Dispatchers.IO) { LandPack.get(getApplication()) }

    private suspend fun <T> persistently(work: suspend () -> T): T {
        for (wait in RETRY_WAITS_MS) {
            try {
                return work()
            } catch (_: IOException) {
                if (_state.value.status == ScanStatus.Captured) _state.update { it.copy(status = ScanStatus.Waiting) }
                delay(wait)
            }
        }
        return work()
    }

    private suspend fun finish(shot: Shot, found: Identified.One) {
        shot.result = found.card
        if (shot.before?.result?.id == found.card.id || shot.after?.result?.id == found.card.id) return
        accept(found.card, found.exact, shot.foil)
    }

    private suspend fun giveUp(shot: Shot) {
        val cards = shot.leftover
        when {
            cards.size in 2..MAX_CHOICES -> _state.update {
                it.copy(status = ScanStatus.Searching, choices = it.choices + Choice(choiceIds++, cards, shot.foil))
            }
            !shot.announced && shot !== current -> return
            else -> {
                retryLater(shot)
                _state.update { it.copy(status = ScanStatus.Missed(shot.evidence.best().name)) }
            }
        }
        _events.send(ScanEvent.Failed)
    }

    private fun retryLater(shot: Shot) {
        viewModelScope.launch {
            delay(RETRY_FAILED_AFTER_MS)
            if (current === shot) {
                leave()
                watch.forget()
            }
        }
    }

    private suspend fun accept(card: ScryfallCard, exact: Boolean, foil: Boolean) {
        if (lookUpOnly) {
            if (foundOne) return
            foundOne = true
            _state.update { it.copy(status = ScanStatus.Found(card)) }
            _events.send(ScanEvent.Added)
            _found.send(card)
        } else {
            addToSession(card, exact, foil)
            _state.update { it.copy(status = ScanStatus.Added(card, exact)) }
            _events.send(ScanEvent.Added)
        }
    }

    fun choose(choice: Choice, card: ScryfallCard?) {
        if (_state.value.choices.none { it.id == choice.id }) return
        _state.update { state -> state.copy(choices = state.choices.filterNot { it.id == choice.id }) }
        if (card != null) viewModelScope.launch { accept(card, exact = true, choice.foil) }
    }

    private fun checkForNext(shot: Shot, snapshot: Snapshot) {
        val card = shot.result
        if ((card == null && shot.landLook == null) || checking?.isActive == true) return snapshot.recycle()
        checking = viewModelScope.launch {
            val other = try { isOther(shot, card, snapshot) } finally { snapshot.recycle() }
            if (current !== shot) return@launch
            otherFrames = if (other) otherFrames + 1 else 0
            if (otherFrames >= OTHER_FRAMES) {
                leave()
                watch.forget()
            }
        }
    }

    private suspend fun isOther(shot: Shot, card: ScryfallCard?, snapshot: Snapshot): Boolean {
        val pack = landPack()
        val look = shot.landLook
        val name = snapshot.text.name
        if (look != null) {
            if (pack == null || name == null) return false
            val typeLine = CardTextParser.findTypeLine(snapshot.lines)?.y
            val scores = withContext(darkroom) { pack.match(name, snapshot.picture, snapshot.guide, typeLine) } ?: return false
            return LandChooser.isOther(pack.printings(name), scores, look)
        }
        if (card == null) return false
        val text = CardTextParser.parse(withContext(darkroom) { reader.withFooter(snapshot.lines, snapshot.picture, snapshot.guide) })
        val key = text.lookupKey
        val sameAsBefore = key == otherKey
        otherKey = key
        return sameAsBefore && text.hasCollectorInfo && text.collectorNumber != card.collectorNumber &&
            shot.evidence.reads.none { it.lookupKey == key }
    }

    override fun onCleared() = reader.close()

    private fun addToSession(card: ScryfallCard, exact: Boolean, foil: Boolean) = _state.update { state ->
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
        viewModelScope.launch {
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

    fun clearSession() = _state.update { it.copy(session = emptyList(), choices = emptyList(), status = ScanStatus.Searching) }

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

        const val MAX_CHOICES = 20

        const val ANNOUNCE_AFTER_MS = 350L
        const val ANNOUNCE_FRAMES = 3

        const val RETRY_FAILED_AFTER_MS = 4_000L
        val RETRY_WAITS_MS = listOf(500L, 2_000L, 4_000L, 8_000L, 15_000L)

        const val LAND_LOOKING_MS = 1_800L

        const val ASKING_MS = 2_000L

        const val UNCLEAR_STILL_MS = 700L

        const val CUT_OFF_FRAMES = 4

        const val LAND_FRAMES_UNKNOWN = 4

        const val OTHER_FRAMES = 2

        val landCards = mutableMapOf<String, ScryfallCard>()
    }
}
