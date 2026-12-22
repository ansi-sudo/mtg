package com.example.mtg.scanner

import com.example.mtg.data.model.Finish
import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.ui.components.CARD_BACK_URL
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

data class PendingScan(val id: Int, val entry: SessionEntry)

data class ScannerUiState(
    val status: ScanStatus = ScanStatus.Searching,
    val session: List<SessionEntry> = emptyList(),
    val choices: List<Choice> = emptyList(),
    val torchOn: Boolean = false,
    val foilMode: Boolean = false,
    val reviewing: Boolean = false,
    val pending: PendingScan? = null,
    val scanning: Boolean = false,
    val completing: Boolean = false,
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
    var confirmScans = false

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
    private var pendingIds = 0

    fun resetStatus() {
        foundOne = false
        _state.update { it.copy(status = ScanStatus.Searching, scanning = false, completing = false) }
    }

    fun cancelShots() {
        shots.values.toList().forEach { it.cancel() }
        _state.update { it.copy(choices = emptyList(), scanning = false, completing = false) }
    }

    fun onFrame(snapshot: Snapshot?) {
        if (foundOne || _state.value.choices.isNotEmpty() || _state.value.reviewing || ((_state.value.pending != null || _state.value.completing) && snapshot != null)) {
            snapshot?.recycle()
            return
        }
        when (watch.see(snapshot?.text, SystemClock.elapsedRealtime())) {
            CardWatch.Seen.Gone -> {
                if (shots.keys.none { !it.done }) setScanning(false)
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
        if (snapshot.framing != Framing.CutOff) setScanning(true) else if (cutOffFrames >= CUT_OFF_FRAMES) setScanning(false)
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
        setScanning(true)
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
        val others = shots.keys.filter { it !== shot && !it.done }
        val pending = state.status == ScanStatus.Captured || state.status == ScanStatus.Waiting
        state.copy(
            status = if (pending && others.none { it.announced }) ScanStatus.Searching else state.status,
            scanning = state.scanning && others.isNotEmpty(),
        )
    }

    private fun setScanning(scanning: Boolean) = _state.update { it.copy(scanning = scanning) }

    private suspend fun develop(shot: Shot, snapshot: Snapshot): Identified.One? {
        val evidence = shot.evidence
        val pack = landPack()
        val name = snapshot.text.name?.takeIf { !snapshot.sideways && pack != null && pack.printings(it).isNotEmpty() }
        val scores = if (name == null) null else withContext(darkroom) {
            pack!!.match(name, snapshot.picture, snapshot.guide, CardTextParser.findTypeLine(snapshot.lines)?.y)
        }
        if (scores != null) {
            evidence.add(scores)
            shot.deadline = shot.since + LAND_LOOKING_MS
            evidence.add(snapshot.text)
            landFound(pack!!, shot, moreToCome = true)?.let { return it }
        }
        val text = withContext(darkroom) { reader.read(snapshot) }
        evidence.add(text)
        if (scores != null) {
            landFound(pack!!, shot, moreToCome = true)?.let { return it }
            val unknown = LandChooser.decide(pack.printings(scores.name), evidence.landScores, evidence.reads) == LandVerdict.Unknown
            if (!unknown || (shot.open && evidence.landScores.size < LAND_FRAMES_UNKNOWN)) return null
        }
        withContext(darkroom) {
            evidence.add(reader.picture(snapshot.picture, snapshot.guide))
            val typeLine = if (snapshot.sideways) null else CardTextParser.findTypeLine(snapshot.lines)?.y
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
            awaitPicture(card)
            _state.update { it.copy(status = ScanStatus.Found(card)) }
            _events.send(ScanEvent.Added)
            _found.send(card)
        } else {
            if (confirmScans) {
                fillBorder(card)
                hold(card, exact, foil)
            } else {
                addToSession(card, exact, foil)
            }
            _state.update { it.copy(status = ScanStatus.Added(card, exact)) }
            _events.send(ScanEvent.Added)
        }
    }

    fun choose(choice: Choice, card: ScryfallCard?) {
        if (_state.value.choices.none { it.id == choice.id }) return
        _state.update { state -> state.copy(choices = state.choices.filterNot { it.id == choice.id }) }
        if (card == null) return
        confirmPending()
        addToSession(card, exact = true, choice.foil)
        _state.update { it.copy(status = ScanStatus.Added(card, exactPrinting = true)) }
        _events.trySend(ScanEvent.Added)
    }

    private suspend fun fillBorder(card: ScryfallCard) = awaitPicture(card, FILL_BORDER_MS)

    private suspend fun awaitPicture(card: ScryfallCard, atLeastMillis: Long = 0) {
        _state.update { it.copy(completing = true, scanning = false) }
        val front = card.card.imageNormal?.let(::preload)
        preload(card.card.imageBack ?: CARD_BACK_URL)
        card.card.imageArtCrop?.let(::preload)
        delay(atLeastMillis)
        withTimeoutOrNull(IMAGE_WAIT_MS) { front?.job?.await() }
    }

    private fun preload(url: String) =
        SingletonImageLoader.get(getApplication()).enqueue(ImageRequest.Builder(getApplication<Application>()).data(url).build())

    private fun hold(card: ScryfallCard, exact: Boolean, foil: Boolean) {
        confirmPending()
        _state.update { it.copy(pending = PendingScan(pendingIds++, SessionEntry(card, 1, exact, foil)), completing = false) }
    }

    fun confirmPending() {
        val entry = _state.value.pending?.entry ?: return
        _state.update { it.copy(pending = null) }
        addToSession(entry.card, entry.exactPrinting, entry.foil)
    }

    fun addPending() {
        confirmPending()
        rearm()
    }

    fun dismissPending() {
        _state.update { it.copy(pending = null, status = ScanStatus.Searching) }
        rearm()
    }

    private fun rearm() {
        setScanning(false)
        leave()
        previous = null
        settleIn()
        watch.forget()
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
        val text = withContext(darkroom) { reader.read(snapshot) }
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

    fun setReviewing(reviewing: Boolean) {
        if (reviewing && _state.value.pending != null) addPending()
        _state.update { it.copy(reviewing = reviewing) }
    }

    fun setQuantity(cardId: String, foil: Boolean, quantity: Int) = _state.update { state ->
        val index = state.session.indexOfFirst { it.card.id == cardId && it.foil == foil }
        val session = state.session.toMutableList()
        if (index >= 0) {
            if (quantity > 0) session[index] = session[index].copy(quantity = quantity) else session.removeAt(index)
        } else {
            val twin = state.session.indexOfFirst { it.card.id == cardId }
            if (twin < 0 || quantity <= 0) return@update state
            session.add(twin + 1, session[twin].copy(foil = foil, quantity = quantity))
        }
        state.copy(session = session)
    }

    fun confirmPrinting(cardId: String) = _state.update { state ->
        state.copy(session = state.session.map { if (it.card.id == cardId) it.copy(exactPrinting = true) else it })
    }

    fun remove(keys: Set<String>): List<IndexedValue<SessionEntry>> {
        val removed = _state.value.session.withIndex().filter { it.value.key in keys }
        _state.update { state -> state.copy(session = state.session.filterNot { it.key in keys }) }
        return removed
    }

    fun removeOne(key: String): List<IndexedValue<SessionEntry>> {
        val index = _state.value.session.indexOfFirst { it.key == key }
        if (index < 0) return emptyList()
        val entry = _state.value.session[index]
        changeQuantity(key, -1)
        return listOf(IndexedValue(index, entry.copy(quantity = 1)))
    }

    fun restore(removed: List<IndexedValue<SessionEntry>>) = _state.update { state ->
        val session = state.session.toMutableList()
        removed.forEach { (index, entry) ->
            val newer = session.indexOfFirst { it.key == entry.key }
            if (newer >= 0) session[newer] = session[newer].copy(quantity = session[newer].quantity + entry.quantity)
            else session.add(index.coerceAtMost(session.size), entry)
        }
        state.copy(session = session)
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
        confirmPending()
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
        val session = state.session.flatMap {
            when (it.key) {
                key -> listOfNotNull(
                    it.copy(quantity = it.quantity - moved).takeIf { left -> left.quantity > 0 },
                    target.takeIf { twin == null },
                )
                target.key -> listOf(it.copy(quantity = it.quantity + moved))
                else -> listOf(it)
            }
        }
        state.copy(session = session)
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

        const val FILL_BORDER_MS = 450L
        const val IMAGE_WAIT_MS = 1_500L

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
