package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PlayedMove
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Square

data class VisualPiece(val id: Int, val piece: Piece, val square: Square)

data class VisualChange(val moverId: Int, val capturedId: Int?, val rookId: Int?, val explodedIds: Set<Int> = emptySet())

/** Dá identidade estável às peças para que a mesma peça viaje de casa em casa. */
class PieceAnimator(position: Position) {
    private var nextId = 0
    var pieces: List<VisualPiece> = emptyList()
        private set

    init {
        reset(position)
    }

    fun reset(position: Position) {
        pieces = position.squares.mapNotNull { sq -> position.pieceAt(sq)?.let { VisualPiece(nextId++, it, sq) } }
    }

    fun at(sq: Square): VisualPiece? = pieces.firstOrNull { it.square == sq }

    fun apply(pm: PlayedMove): VisualChange {
        if (pm.isDrop) {
            val v = VisualPiece(nextId++, pm.moved, pm.move.to)
            pieces = pieces + v
            return VisualChange(v.id, null, null)
        }
        val mover = at(pm.move.from) ?: error("Sem peça visual em ${pm.move.from}")
        val captured = pm.capturedSquare?.let { at(it) }
        val rook = pm.rookMove?.let { at(it.first) }
        val blown = pm.exploded.mapNotNull { at(it.first)?.id }.toSet()
        val landed = pm.move.promotion?.let { Piece(mover.piece.side, it) } ?: mover.piece
        pieces = pieces.mapNotNull { v ->
            when (v.id) {
                captured?.id -> null
                in blown -> null
                mover.id -> v.copy(square = pm.landing, piece = landed)
                rook?.id -> v.copy(square = pm.rookMove!!.second)
                else -> v
            }
        }
        // no atômico quem captura também explode
        if (pm.moverExplodes) pieces = pieces.filter { it.id != mover.id }
        return VisualChange(mover.id, captured?.id, rook?.id, blown)
    }
}
