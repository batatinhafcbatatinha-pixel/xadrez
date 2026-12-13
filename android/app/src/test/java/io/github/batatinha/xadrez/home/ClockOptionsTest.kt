package io.github.batatinha.xadrez.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockOptionsTest {
    @Test
    fun `tem partidas longas e sem limite`() {
        assertTrue(60 in CLOCK_OPTIONS)
        assertTrue(0 in CLOCK_OPTIONS)
        assertEquals("1 hora", clockLabel(60))
        assertEquals("Sem limite", clockLabel(0))
        assertEquals("30 min", clockLabel(30))
    }
}
