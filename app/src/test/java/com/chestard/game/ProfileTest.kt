package com.chestard.game

import org.junit.Assert.*
import org.junit.Test

class ProfileTest {
    @Test
    fun restoreAtEveryPhase() {
        var data = Profile().begin(Mode.Classic)
        repeat(12) {
            val turn = GameEngine(data.active!!) { 6 }
            turn.start()
            while (!turn.done) {
                assertEquals(data, Snapshot.decode(Snapshot.encode(data)))
                turn.advance()
            }
            data = Snapshot.decode(Snapshot.encode(data.commit(turn)))
            assertTrue(runCatching { data.commit(turn) }.isFailure)
        }
        assertTrue(
            data.awards.containsAll(listOf("First Roll", "Six Appeal", "Living on the Edge"))
        )
        assertNull(data.active)
        assertEquals(120, data.best(Mode.Classic))
        assertEquals(0, data.best(Mode.Turbo))
        assertEquals(1, data.finished)
        assertEquals(12, data.placed)
        assertEquals(12, data.faces.last())
    }

    @Test
    fun luckyEarnAndSpend() {
        var p = Profile().begin(Mode.Lucky)
        for (face in List(3) { listOf(2, 3, 4, 5, 6) }.flatten()) {
            val e = GameEngine(p.active!!) { face }
            e.start()
            while (!e.done) e.advance()
            p = p.commit(e)
        }
        val stack = GameEngine(p.active!!)
        assertTrue(stack.start(0))
        while (!stack.done) stack.advance()
        p = p.commit(stack)
        assertEquals(3, p.rows)
        assertEquals(15, p.faces.sum())
        assertTrue("Triple Threat" in p.awards)
        assertEquals(780, p.active!!.score)
    }
}
