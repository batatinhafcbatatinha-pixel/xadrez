package io.github.batatinha.xadrez.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class FenTest {
    @Test fun startFenRoundTrip() = assertEquals(
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1", Position.START.toFen())

    @Test fun parsesEnPassantAndClocks() {
        val p = Position.fromFen("rnbqkbnr/pp1ppppp/8/2p5/4P3/8/PPPP1PPP/RNBQKBNR w KQkq c6 0 2")
        assertEquals(Square.parse("c6"), p.enPassant)
        assertEquals(2, p.fullmoveNumber)
        assertEquals(Piece(Side.BLACK, PieceType.PAWN), p.pieceAt(Square.parse("c5")))
    }

    @Test fun squareNames() {
        assertEquals("a1", Square(0).name)
        assertEquals("h8", Square(63).name)
    }

    @Test fun uciRoundTrip() = assertEquals("e7e8q", Move.parseUci("e7e8q").uci)

    @Test(expected = IllegalArgumentException::class) fun rejectsBadFen() {
        Position.fromFen("x")
    }
}
