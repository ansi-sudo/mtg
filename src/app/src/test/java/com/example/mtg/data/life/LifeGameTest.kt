package com.example.mtg.data.life

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LifeGameTest {

    private val game = LifeGame.newGame(4, 40)

    @Test
    fun newGameSeatsPlayersAtStartingLife() {
        assertEquals(4, game.players.size)
        assertEquals(listOf(40, 40, 40, 40), game.players.map { it.life })
        assertEquals(listOf("Player 1", "Player 2", "Player 3", "Player 4"), game.players.map { it.name })
    }

    @Test
    fun playerCountIsClamped() {
        assertEquals(2, LifeGame.newGame(1, 20).players.size)
        assertEquals(6, LifeGame.newGame(9, 20).players.size)
    }

    @Test
    fun quickChangesMergeInHistory() {
        val g = game.changeLife(0, -1, 1_000).changeLife(0, -1, 2_000).changeLife(0, -1, 3_000)
        assertEquals(37, g.player(0)!!.life)
        assertEquals(1, g.history.size)
        assertEquals(-3, g.history.single().delta)
        assertEquals(37, g.history.single().valueAfter)
    }

    @Test
    fun slowChangesAreSeparateEntries() {
        val g = game.changeLife(0, -1, 1_000).changeLife(0, -1, 1_000 + LifeGame.MERGE_WINDOW_MS + 1)
        assertEquals(2, g.history.size)
    }

    @Test
    fun changesToOtherPlayersAreSeparateEntries() {
        val g = game.changeLife(0, -2, 1_000).changeLife(1, -2, 1_100)
        assertEquals(2, g.history.size)
    }

    @Test
    fun aChangeThatCancelsOutLeavesNoEntry() {
        val g = game.changeLife(0, -1, 1_000).changeLife(0, 1, 1_500)
        assertEquals(40, g.player(0)!!.life)
        assertEquals(0, g.history.size)
    }

    @Test
    fun playersAreOutAtZeroLife() {
        assertNull(game.player(0)!!.outReason)
        assertEquals("Out of life", game.changeLife(0, -40, 0).player(0)!!.outReason)
    }

    @Test
    fun restartKeepsNamesAndColoursButResetsEverythingElse() {
        val played = game.rename(0, "  Alice ").recolor(0, 5).changeLife(0, -10, 0)
        val fresh = played.restart()
        assertEquals("Alice", fresh.player(0)!!.name)
        assertEquals(5, fresh.player(0)!!.color)
        assertEquals(40, fresh.player(0)!!.life)
        assertEquals(0, fresh.history.size)
    }

    @Test
    fun blankNamesAreIgnored() {
        assertEquals("Player 1", game.rename(0, "   ").player(0)!!.name)
    }

    @Test
    fun formatCarriesOverToNewGamesUnlessChanged() {
        val standard = LifeGame.newGame(2, 20, format = LifeFormat.Standard)
        assertEquals(LifeFormat.Standard, standard.restart().format)
        assertEquals(LifeFormat.Standard, LifeGame.newGame(3, 20, standard).format)
        assertEquals(LifeFormat.Commander, LifeGame.newGame(4, 40, standard, LifeFormat.Commander).format)
    }

    @Test
    fun concedingKnocksAPlayerOutUntilUndone() {
        val g = game.toggleConcede(0)
        assertEquals("Conceded", g.outReason(g.player(0)!!))
        assertNull(g.toggleConcede(0).let { it.outReason(it.player(0)!!) })
    }

    @Test
    fun drainTakesFromEachOpponentStillInAndGivesItAll() {
        val g = game.changeLife(3, -40, 0).drain(0, 2, 10)
        assertEquals(44, g.player(0)!!.life)
        assertEquals(38, g.player(1)!!.life)
        assertEquals(0, g.player(3)!!.life)
    }

    @Test
    fun flippingTurnsAPanelRoundAndSurvivesANewGame() {
        val g = game.toggleFlip(2)
        assertEquals(true, g.player(2)!!.flipped)
        assertEquals(true, g.restart().player(2)!!.flipped)
        assertEquals(false, g.toggleFlip(2).player(2)!!.flipped)
    }

    @Test
    fun undoDescribesWhatItTakesAway() {
        val named = game.rename(0, "Tom").rename(1, "David")
        assertEquals("Tom −3", describeUndo(named.changeLife(0, -3, 0), named))
        assertEquals("Tom −1 · David +2", describeUndo(named.changeLife(0, -1, 0).changeLife(1, 2, 0), named))
        assertEquals("life changes for 4 players", describeUndo(named.changeEveryone(1, 0), named))
        assertEquals("Tom conceding", describeUndo(named.toggleConcede(0), named))
        assertEquals("Tom's colour", describeUndo(named.recolor(0, 9), named))
        assertEquals("new game", describeUndo(LifeGame.newGame(2, 20), named))
        assertNull(describeUndo(named, named))
    }
}
