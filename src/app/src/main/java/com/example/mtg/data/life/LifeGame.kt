package com.example.mtg.data.life

data class LifePlayer(
    val id: Int,
    val name: String,
    val color: Int,
    val life: Int,
    val conceded: Boolean = false,
    val flipped: Boolean = false,
) {
    val outReason: String?
        get() = when {
            conceded -> "Conceded"
            life <= 0 -> "Out of life"
            else -> null
        }
}

enum class LifeFormat(val label: String, val startingLife: Int, val players: Int) {
    Commander("Commander", 40, 4),
    Standard("Standard", 20, 2),
    Brawl("Brawl", 25, 2),
    Oathbreaker("Oathbreaker", 20, 4),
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
    val format: LifeFormat = LifeFormat.Commander,
    val history: List<LifeEvent> = emptyList(),
) {
    fun player(id: Int): LifePlayer? = players.firstOrNull { it.id == id }

    fun outReason(player: LifePlayer): String? = player.outReason

    val inProgress: Boolean get() = history.isNotEmpty()

    fun changeLife(playerId: Int, delta: Int, now: Long): LifeGame {
        val p = player(playerId) ?: return this
        if (delta == 0) return this
        val life = p.life + delta
        return update(playerId) { it.copy(life = life) }.log(LifeEvent(playerId, delta, life, now))
    }

    fun drain(playerId: Int, amount: Int, now: Long): LifeGame {
        if (amount == 0 || player(playerId) == null) return this
        val opponents = players.filter { it.id != playerId && outReason(it) == null }
        if (opponents.isEmpty()) return this
        var g = this
        opponents.forEach { g = g.changeLife(it.id, -amount, now) }
        return g.changeLife(playerId, amount * opponents.size, now)
    }

    fun eachOpponentLoses(playerId: Int, amount: Int, now: Long): LifeGame {
        var g = this
        players.filter { it.id != playerId && outReason(it) == null }.forEach { g = g.changeLife(it.id, -amount, now) }
        return g
    }

    fun changeEveryone(amount: Int, now: Long): LifeGame {
        var g = this
        players.filter { outReason(it) == null }.forEach { g = g.changeLife(it.id, amount, now) }
        return g
    }

    fun toggleConcede(playerId: Int) = update(playerId) { it.copy(conceded = !it.conceded) }

    fun rename(playerId: Int, name: String): LifeGame {
        val clean = name.trim()
        return if (clean.isEmpty()) this else update(playerId) { it.copy(name = clean.take(MAX_NAME_LENGTH)) }
    }

    fun recolor(playerId: Int, color: Int) = update(playerId) { it.copy(color = color) }

    fun toggleFlip(playerId: Int) = update(playerId) { it.copy(flipped = !it.flipped) }

    fun restart() = newGame(players.size, startingLife, this, format)

    private fun update(playerId: Int, change: (LifePlayer) -> LifePlayer) =
        copy(players = players.map { if (it.id == playerId) change(it) else it })

    private fun log(event: LifeEvent): LifeGame {
        val last = history.lastOrNull()
        val merged = last != null && last.playerId == event.playerId && event.at - last.at <= MERGE_WINDOW_MS
        val history = if (merged) {
            val combined = last!!.copy(delta = last.delta + event.delta, valueAfter = event.valueAfter, at = event.at)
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
        const val COLOR_COUNT = 16

        fun newGame(
            playerCount: Int,
            startingLife: Int,
            previous: LifeGame? = null,
            format: LifeFormat = previous?.format ?: LifeFormat.Commander,
        ): LifeGame {
            val count = playerCount.coerceIn(MIN_PLAYERS, MAX_PLAYERS)
            return LifeGame(
                players = (0 until count).map { id ->
                    val old = previous?.player(id)
                    LifePlayer(
                        id = id,
                        name = old?.name ?: "Player ${id + 1}",
                        color = old?.color ?: (id % COLOR_COUNT),
                        life = startingLife,
                        flipped = old?.flipped ?: false,
                    )
                },
                startingLife = startingLife,
                format = format,
            )
        }
    }
}

fun describeUndo(undone: LifeGame, restored: LifeGame): String? {
    if (undone.players.size != restored.players.size || undone.startingLife != restored.startingLife ||
        undone.format != restored.format || (undone.history.isEmpty() && restored.history.isNotEmpty())
    ) return "new game"
    val pairs = undone.players.mapNotNull { u -> restored.player(u.id)?.let { u to it } }
    pairs.firstOrNull { (u, r) -> u.conceded != r.conceded }?.let { (u, _) ->
        return if (u.conceded) "${u.name} conceding" else "${u.name} rejoining"
    }
    val lifeChanges = pairs.filter { (u, r) -> u.life != r.life }
    if (lifeChanges.isNotEmpty()) {
        if (lifeChanges.size > 2) return "life changes for ${lifeChanges.size} players"
        return lifeChanges.joinToString(" · ") { (u, r) ->
            val d = u.life - r.life
            "${r.name} ${if (d > 0) "+$d" else "−${-d}"}"
        }
    }
    pairs.firstOrNull { (u, r) -> u.name != r.name }?.let { (_, r) -> return "renaming ${r.name}" }
    pairs.firstOrNull { (u, r) -> u.color != r.color }?.let { (_, r) -> return "${r.name}'s colour" }
    pairs.firstOrNull { (u, r) -> u.flipped != r.flipped }?.let { (_, r) -> return "turning ${r.name}'s side" }
    return null
}
