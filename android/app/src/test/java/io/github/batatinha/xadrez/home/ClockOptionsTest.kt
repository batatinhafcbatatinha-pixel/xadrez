package io.github.batatinha.xadrez.home

import io.github.batatinha.xadrez.match.TimeControl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockOptionsTest {
    @Test
    fun `tem bullet, blitz, partidas longas e sem limite`() {
        val cats = TimeControl.OPTIONS.map { it.category }.toSet()
        assertTrue(cats.containsAll(setOf("bullet", "blitz", "rápida", "clássica", "sem limite")))
        assertEquals("1h", TimeControl(60).label)
        assertEquals("∞", TimeControl(0).label)
        assertEquals("3+2", TimeControl(3, 2).label)
        assertEquals("blitz", TimeControl(3, 2).category)
        assertEquals("bullet", TimeControl(1).category)
    }

    @Test
    fun `codifica e decodifica`() {
        for (t in TimeControl.OPTIONS) assertEquals(t, TimeControl.decode(t.encode()))
    }
}
