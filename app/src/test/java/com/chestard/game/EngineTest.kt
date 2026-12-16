package com.chestard.game

import org.junit.Assert.*
import org.junit.Test

fun resolve(state: GameState, face: Int, stack: Int? = null): GameState {
    val engine = GameEngine(state) { face }
    assertTrue(engine.start(stack))
    while (!engine.done) {
        assertFalse(engine.start())
        engine.advance()
    }
    engine.advance()
    return engine.result()
}

class EngineTest {
    @Test
    fun emptyAndGravity() {
        val board = GameBoard()
        for (r in 0..11) for (c in 0..5) assertFalse(board[r, c])
        assertEquals(6, board.snapshot().size)
        for (face in 1..6) {
            board.drop(face - 1)
            assertTrue(board[0, face - 1])
            val game = resolve(resolve(GameState(), face), face)
            assertEquals(2, game.heights[face - 1])
            assertEquals(2, game.heights.sum())
            assertEquals(20, game.score)
        }
    }

    @Test
    fun validDie() {
        repeat(5000) { assertTrue(GameEngine(GameState()).apply { start() }.face in 1..6) }
    }

    @Test
    fun clearsAndLevels() {
        val end = resolve(GameState(heights = listOf(0, 1, 2, 3, 4, 5), rows = 9), 1)
        assertEquals(listOf(0, 0, 1, 2, 3, 4), end.heights)
        assertEquals(110, end.score)
        assertEquals(2, end.level)
    }

    @Test
    fun topAndRescue() {
        val end = resolve(GameState(heights = listOf(11, 0, 1, 1, 1, 1)), 1)
        assertTrue(end.over)
        assertFalse(GameEngine(end).start())
        val rescue = resolve(GameState(heights = listOf(11, 1, 1, 1, 1, 1)), 1)
        assertFalse(rescue.over)
        assertEquals(11, rescue.heights.first())
    }

    @Test
    fun combos() {
        assertEquals(listOf(0, 100, 300, 600, 1000, 1500), (0..5).map(::bonus))
        for (n in 1..3) {
            val end = resolve(GameState(Mode.Lucky, listOf(0, n, 3, 4, 5, 6), charges = 1), 1, 0)
            assertEquals(n, end.combo)
            assertEquals(30 + bonus(n), end.score)
            assertEquals(0, end.charges)
            assertEquals(0, end.rolls)
        }
    }

    @Test
    fun boundaries() {
        assertFalse(GameEngine(GameState()).start(1))
        assertFalse(GameEngine(GameState(Mode.Lucky, List(6) { 10 }, charges = 1)).start(0))
        assertTrue(runCatching { GameBoard(List(6) { 12 }).drop(0) }.isFailure)
        assertTrue(runCatching { GameEngine(GameState()) { 7 }.start() }.isFailure)
    }
}
