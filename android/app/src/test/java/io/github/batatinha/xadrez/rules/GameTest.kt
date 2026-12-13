package io.github.batatinha.xadrez.rules

import org.junit.Assert.assertEquals
import org.junit.Test

class GameTest {
    private fun Game.moves(s: String) = s.split(" ").forEach { play(Move.parseUci(it)) }

    @Test fun foolsMate() {
        val g = Game(); g.moves("f2f3 e7e5 g2g4 d8h4")
        assertEquals(Outcome.Checkmate(Side.BLACK), g.outcome)
        assertEquals("Qh4#", g.history.last().san)
    }

    @Test fun stalemate() {
        val g = Game(Position.fromFen("7k/8/6K1/8/8/8/8/5Q2 w - - 0 1")); g.moves("f1f7")
        assertEquals(Outcome.Stalemate, g.outcome)
    }

    @Test fun threefold() {
        val g = Game(); repeat(2) { g.moves("g1f3 g8f6 f3g1 f6g8") }
        assertEquals(Outcome.Threefold, g.outcome)
    }

    @Test fun insufficient() {
        val g = Game(Position.fromFen("8/8/8/4k3/8/8/3nK3/8 w - - 0 1")); g.moves("e2d2")
        assertEquals(Outcome.Insufficient, g.outcome)
    }

    @Test fun fiftyMoves() {
        val g = Game(Position.fromFen("4k3/8/8/8/8/8/8/R3K3 w - - 99 80")); g.moves("a1a2")
        assertEquals(Outcome.FiftyMoves, g.outcome)
    }

    @Test fun undoRestores() {
        val g = Game(); g.moves("e2e4"); g.undo()
        assertEquals(Position.START.toFen(), g.position.toFen())
    }

    @Test fun castlingMovesRookToo() {
        val g = Game(Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"))
        assertEquals(Square.parse("h1") to Square.parse("f1"), g.play(Move.parseUci("e1g1")).rookMove)
    }

    @Test fun enPassantReportsCapturedSquare() {
        val g = Game(Position.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"))
        val pm = g.play(Move.parseUci("e5d6"))
        assertEquals(Square.parse("d5"), pm.capturedSquare)
        assertEquals(PieceType.PAWN, pm.captured?.type)
    }

    @Test fun materialBalance() {
        val g = Game(); g.moves("e2e4 d7d5 e4d5")
        assertEquals(1, g.materialBalance())
    }

    @Test fun savedRoundTrip() {
        val g = Game(); g.moves("e2e4")
        assertEquals(g.position.toFen(), Game.fromSaved(g.toSaved()).position.toFen())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsIllegal() {
        Game().play(Move.parseUci("e2e5"))
    }

    @Test fun timeoutGivesWinToOpponent() {
        val g = Game(); g.moves("e2e4")
        g.timeout(Side.BLACK)
        assertEquals(Outcome.Timeout(Side.WHITE), g.outcome)
    }

    @Test fun timeoutAfterGameOverChangesNothing() {
        val g = Game(); g.moves("f2f3 e7e5 g2g4 d8h4")
        g.timeout(Side.BLACK)
        assertEquals(Outcome.Checkmate(Side.BLACK), g.outcome)
    }
}
