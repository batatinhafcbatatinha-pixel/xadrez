package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Square
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PieceAnimatorTest {
    private fun sq(s: String) = Square.parse(s)

    @Test fun startHas32Pieces() = assertEquals(32, PieceAnimator(Position.START).pieces.size)

    @Test fun moverKeepsId() {
        val a = PieceAnimator(Position.START)
        val id = a.at(sq("e2"))!!.id
        val g = Game(); val change = a.apply(g.play(Move.parseUci("e2e4")))
        assertEquals(id, a.at(sq("e4"))!!.id)
        assertEquals(id, change.moverId)
        assertNull(a.at(sq("e2")))
    }

    @Test fun captureRemovesVictim() {
        val g = Game(Position.fromFen("4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1"))
        val a = PieceAnimator(g.position)
        val victim = a.at(sq("d5"))!!.id
        val change = a.apply(g.play(Move.parseUci("e4d5")))
        assertEquals(victim, change.capturedId)
        assertEquals(2 + 1, a.pieces.size)
    }

    @Test fun enPassantRemovesPawnBehind() {
        val g = Game(Position.fromFen("4k3/8/8/3pP3/8/8/8/4K3 w - d6 0 1"))
        val a = PieceAnimator(g.position)
        a.apply(g.play(Move.parseUci("e5d6")))
        assertNull(a.at(sq("d5")))
    }

    @Test fun castlingMovesRook() {
        val g = Game(Position.fromFen("r3k2r/8/8/8/8/8/8/R3K2R w KQkq - 0 1"))
        val a = PieceAnimator(g.position)
        val rook = a.at(sq("h1"))!!.id
        val change = a.apply(g.play(Move.parseUci("e1g1")))
        assertEquals(rook, a.at(sq("f1"))!!.id)
        assertEquals(rook, change.rookId)
    }

    @Test fun promotionChangesType() {
        val g = Game(Position.fromFen("4k3/P7/8/8/8/8/8/4K3 w - - 0 1"))
        val a = PieceAnimator(g.position)
        a.apply(g.play(Move.parseUci("a7a8q")))
        assertEquals(PieceType.QUEEN, a.at(sq("a8"))!!.piece.type)
    }
}
