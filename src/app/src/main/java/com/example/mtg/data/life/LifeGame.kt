package com.example.mtg.data.life

/*
 * Life counter model. Plain immutable data so undo is just "keep the old LifeGame".
 * History entries merge when the same player changes again within 3 s, so tapping -1
 * five times logs one "-5" instead of five "-1"s.
 */

data class LifePlayer(
    val id: Int,
    val name: String,
    /** Index into PlayerColors (ui). */
    val color: Int,
    val life: Int,
) {
    val outReason: String?
        get() = if (life <= 0) "Out of life" else null
}

data class LifeEvent(
    val playerId: Int,
    val delta: Int,
    val valueAfter: Int,
    val at: Long,
)

data class LifeGame(
    val players: List<LifePlayer>,
    val startingLife: Int,
    val history: List<LifeEvent> = emptyList(),
) {
    fun player(id: Int): LifePlayer? = players.firstOrNull { it.id == id }

    fun changeLife(playerId: Int, delta: Int, now: Long): LifeGame {
        val p = player(playerId) ?: return this
        if (delta == 0) return this
        val life = p.life + delta
        return update(playerId) { it.copy(life = life) }.log(LifeEvent(playerId, delta, life, now))
    }

    fun rename(playerId: Int, name: String): LifeGame {
        val clean = name.trim()
        return if (clean.isEmpty()) this else update(playerId) { it.copy(name = clean.take(MAX_NAME_LENGTH)) }
    }

    fun recolor(playerId: Int, color: Int) = update(playerId) { it.copy(color = color) }

    fun restart() = newGame(players.size, startingLife, this)

    private fun update(playerId: Int, change: (LifePlayer) -> LifePlayer) =
        copy(players = players.map { if (it.id == playerId) change(it) else it })

    private fun log(event: LifeEvent): LifeGame {
        val last = history.lastOrNull()
        val merged = last != null && last.playerId == event.playerId && event.at - last.at <= MERGE_WINDOW_MS
        val history = if (merged) {
            val combined = last!!.copy(delta = last.delta + event.delta, valueAfter = event.valueAfter, at = event.at)
            // +1 then -1 = nothing happened
            if (combined.delta == 0) history.dropLast(1) else history.dropLast(1) + combined
        } else {
            history + event
        }
        return copy(history = history.takeLast(MAX_HISTORY))
    }

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 6
        const val MERGE_WINDOW_MS = 3_000L
        const val MAX_HISTORY = 500
        const val MAX_NAME_LENGTH = 20

        /** New game; names and colors carry over from [previous] so you don't retype them. */
        fun newGame(playerCount: Int, startingLife: Int, previous: LifeGame? = null): LifeGame {
            val count = playerCount.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
            return LifeGame(
                players = (0 until count).map { id ->
                    val old = previous?.player(id)
                    LifePlayer(
                        id = id,
                        name = old?.name ?: "Player ${id + 1}",
                        color = old?.color ?: id,
                        life = startingLife,
                    )
                },
                startingLife = startingLife,
            )
        }
    }
}
