package com.example.mtg.scanner

class CardWatch {

    enum class Seen { NewCard, SameCard, Unclear, Gone }

    private var name: String? = null
    private var watching = false
    private var lastSeenAt = 0L
    private var strangers = 0

    fun see(text: CardText?, now: Long): Seen {
        if (text == null) {
            if (!watching || now - lastSeenAt <= GONE_AFTER_MS) return Seen.Unclear
            forget()
            return Seen.Gone
        }
        val known = name
        val seen = when {
            !watching -> Seen.NewCard
            text.name == null || known == null || CardTextParser.nameSimilarity(known, text.name) >= CardTextParser.SAME_NAME -> Seen.SameCard
            ++strangers >= STRANGERS_TO_SWITCH -> Seen.NewCard
            else -> Seen.Unclear
        }
        lastSeenAt = now
        if (seen == Seen.NewCard) name = text.name else if (seen == Seen.SameCard && known == null) name = text.name
        if (seen != Seen.Unclear) strangers = 0
        watching = true
        return seen
    }

    fun forget() {
        watching = false
        name = null
        strangers = 0
    }

    private companion object {
        const val GONE_AFTER_MS = 500L
        const val STRANGERS_TO_SWITCH = 2
    }
}
