package com.example.mtg.scanner

import android.graphics.Bitmap
import android.graphics.RectF
import android.os.SystemClock
import com.example.mtg.data.scryfall.ScryfallCard
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeoutOrNull

class Snapshot(
    val picture: Bitmap,
    val guide: RectF,
    val lines: List<OcrLine>,
    val text: CardText,
    val sharpness: Float,
    val sideways: Boolean = false,
) {
    val framing = CardFraming.of(lines)

    fun recycle() = picture.recycle()
}

class Shot(val foil: Boolean, val before: Shot?) {

    val since = SystemClock.elapsedRealtime()
    val evidence = CardEvidence()

    var result: ScryfallCard? = null
    var done = false
    var landLook: Pair<String, String>? = null
    var announced = false
    var after: Shot? = null

    var leftover: List<ScryfallCard> = emptyList()
    var deadline = since + READING_MS
    var askedAt: Long? = null

    var frames = 0
        private set
    var open = true
        private set

    private var waiting: Snapshot? = null
    private val changed = Channel<Unit>(Channel.CONFLATED)

    fun offer(snapshot: Snapshot) {
        frames++
        val kept = waiting
        if (kept != null && kept.sharpness >= snapshot.sharpness) return snapshot.recycle()
        kept?.recycle()
        waiting = snapshot
        changed.trySend(Unit)
    }

    suspend fun next(): Snapshot? {
        while (true) {
            waiting?.let { waiting = null; return it }
            val left = deadline - SystemClock.elapsedRealtime()
            if (!open || left <= 0) return null
            withTimeoutOrNull(left) { changed.receive() }
        }
    }

    fun close() {
        open = false
        changed.trySend(Unit)
    }

    fun discard() {
        waiting?.recycle()
        waiting = null
        done = true
    }

    companion object {
        const val READING_MS = 500L
    }
}
