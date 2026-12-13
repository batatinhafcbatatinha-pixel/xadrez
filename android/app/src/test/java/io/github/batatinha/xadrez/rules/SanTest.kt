package io.github.batatinha.xadrez.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class SanTest {
    @Test fun basics() {
        assertEquals("Nf3", Position.START.san(Move.parseUci("g1f3")))
        assertEquals("e4", Position.START.san(Move.parseUci("e2e4")))
    }

    @Test fun castleAndPromo() {
        val p = Position.fromFen("4k3/1P6/8/8/8/8/8/R3K2R w KQ - 0 1")
        assertEquals("O-O-O", p.san(Move.parseUci("e1c1")))
        assertEquals("b8=Q+", p.san(Move.parseUci("b7b8q")))
    }

    @Test fun pawnCapture() = assertEquals("exd5",
        Position.fromFen("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1").san(Move.parseUci("e4d5")))

    @Test fun disambiguation() = assertEquals("Nbd2",
        Position.fromFen("4k3/8/8/8/8/5N2/8/1N2K3 w - - 0 1").san(Move.parseUci("b1d2")))
}
