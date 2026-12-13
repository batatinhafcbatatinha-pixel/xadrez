package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardFeelTest {
    private fun sq(s: String) = Square.parse(s)

    @Test fun oneSquareIsMin() = assertEquals(100, BoardFeel.travelMs(sq("e2"), sq("e3")))
    @Test fun longDiagonalIsMax() = assertEquals(180, BoardFeel.travelMs(sq("a1"), sq("h8")))
    @Test fun monotonic() = assertTrue(BoardFeel.travelMs(sq("e2"), sq("e4")) in 101..179)
}
