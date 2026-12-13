package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PlayedMove
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Square

data class VisualPiece(val id: Int, val piece: Piece, val square: Square)

data class VisualChange(val moverId: Int, val capturedId: Int?, val rookId: Int?)

/** Dá identidade estável às peças para que a mesma peça viaje de casa em casa. */
class PieceAnimator(position: Position) {
    private var nextId = 0
    var pieces: List<VisualPiece> = emptyList()
        private set

    init {
        reset(position)
    }

    fun reset(position: Position) {
        pieces = (0..63).mapNotNull { i -> position.pieceAt(Square(i))?.let { VisualPiece(nextId++, it, Square(i)) } }
    }

    fun at(sq: Square): VisualPiece? = pieces.firstOrNull { it.square == sq }

    fun apply(pm: PlayedMove): VisualChange {
        val mover = at(pm.move.from) ?: error("Sem peça visual em ${pm.move.from}")
        val captured = pm.capturedSquare?.let { at(it) }
        val rook = pm.rookMove?.let { at(it.first) }
        val landed = pm.move.promotion?.let { Piece(mover.piece.side, it) } ?: mover.piece
        pieces = pieces.mapNotNull { v ->
            when (v.id) {
                captured?.id -> null
                mover.id -> v.copy(square = pm.move.to, piece = landed)
                rook?.id -> v.copy(square = pm.rookMove!!.second)
                else -> v
            }
        }
        return VisualChange(mover.id, captured?.id, rook?.id)
    }
}
