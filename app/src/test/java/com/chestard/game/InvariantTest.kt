package com.chestard.game

import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class InvariantTest {
    @Test
    fun seededRunsPreserveAllCheckers() {
        val random = Random(3917)
        Mode.entries.forEach { mode ->
            repeat(100) {
                var game = GameState(mode)
                while (!game.over) {
                    val column = if (game.charges > 0) game.heights.indexOf(0) else null
                    val engine = GameEngine(game) { random.nextInt(1, 7) }
                    assertTrue(engine.start(column))
                    while (!engine.done) engine.advance()
                    val next = engine.result()
                    assertEquals(next.placed, next.rows * 6 + next.heights.sum())
                    assertEquals(0, next.heights.min())
                    assertTrue(next.heights.max() <= 12)
                    assertEquals(next.score, game.score + 10 * engine.count + bonus(engine.cleared))
                    if (mode != Mode.Lucky) assertTrue(next.combo <= 1)
                    game = next
                }
            }
        }
    }

    @Test
    fun thresholdsAndTables() {
        var profile = Profile()
        repeat(15) { i ->
            profile =
                profile
                    .begin(Mode.Turbo)
                    .copy(active = GameState(Mode.Turbo, score = 100 * i))
                    .archive()
        }
        assertEquals((14 downTo 5).map { it * 100 }, profile.scores[1])
        assertEquals(3000L, GameState().interval)
        assertEquals(650L, GameState(rows = 500).interval)
        assertEquals(51, GameState(rows = 500).level)
        assertEquals(3, styles.indices.count { required(it, 0) == 0 })
    }
}
