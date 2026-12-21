package io.github.batatinha.xadrez.board

import io.github.batatinha.xadrez.rules.Piece
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.Square
import io.github.batatinha.xadrez.rules.Variant

/**
 * Casas para onde a peça em [from] poderia ir num pre-move. Como o adversário ainda vai jogar,
 * as peças no caminho não bloqueiam e qualquer casa ao alcance vale (inclusive a de uma peça
 * nossa, prevendo uma recaptura). A legalidade é conferida só na hora de executar.
 */
fun premoveTargets(pos: Position, from: Square): Set<Square> =
    pos.pieceAt(from)?.let { premoveTargets(it, from, pos.variant) } ?: emptySet()

/** Mesmo cálculo, para uma peça numa casa da posição imaginada (com pre-moves anteriores aplicados). */
fun premoveTargets(piece: Piece, from: Square, v: Variant): Set<Square> {
    val out = mutableSetOf<Square>()
    fun add(f: Int, r: Int) { if (v.inBounds(f, r)) out += Square.of(f, r) }
    fun rays(dirs: List<Pair<Int, Int>>) {
        for ((df, dr) in dirs) {
            var f = from.file + df
            var r = from.rank + dr
            while (v.inBounds(f, r)) { out += Square.of(f, r); f += df; r += dr }
        }
    }
    val straight = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
    val diagonal = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
    when (piece.type) {
        PieceType.KNIGHT -> listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
            .forEach { (df, dr) -> add(from.file + df, from.rank + dr) }
        PieceType.BISHOP -> rays(diagonal)
        PieceType.ROOK -> rays(straight)
        PieceType.QUEEN -> rays(straight + diagonal)
        PieceType.KING -> {
            (straight + diagonal).forEach { (df, dr) -> add(from.file + df, from.rank + dr) }
            // roque: o rei ainda na casa inicial pode mirar duas casas para os lados
            val home = if (piece.side == Side.WHITE) 0 else v.ranks - 1
            if (from.rank == home) { add(from.file + 2, home); add(from.file - 2, home) }
        }
        PieceType.PAWN -> {
            val dir = if (piece.side == Side.WHITE) 1 else -1
            val start = if (piece.side == Side.WHITE) 1 else v.ranks - 2
            add(from.file, from.rank + dir)
            if (from.rank == start) add(from.file, from.rank + 2 * dir)
            add(from.file - 1, from.rank + dir)
            add(from.file + 1, from.rank + dir)
        }
        else -> {}
    }
    out -= from
    return out
}
