package io.github.batatinha.xadrez.rules

import kotlin.jvm.JvmInline

enum class Side {
    WHITE, BLACK;

    val other: Side get() = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val fenChar: Char) {
    PAWN(1, 'p'), KNIGHT(3, 'n'), BISHOP(3, 'b'), ROOK(5, 'r'), QUEEN(9, 'q'), KING(0, 'k');

    companion object {
        fun fromChar(c: Char): PieceType =
            entries.firstOrNull { it.fenChar == c.lowercaseChar() }
                ?: throw IllegalArgumentException("Peça inválida: $c")
    }
}

data class Piece(val side: Side, val type: PieceType) {
    val fenChar: Char get() = if (side == Side.WHITE) type.fenChar.uppercaseChar() else type.fenChar

    companion object {
        fun fromFenChar(c: Char) = Piece(if (c.isUpperCase()) Side.WHITE else Side.BLACK, PieceType.fromChar(c))
    }
}

/** Casa do tabuleiro: 0 = a1, 7 = h1, 63 = h8. */
@JvmInline
value class Square(val index: Int) {
    val file: Int get() = index % 8
    val rank: Int get() = index / 8
    val name: String get() = "${'a' + file}${rank + 1}"

    override fun toString() = name

    companion object {
        fun of(file: Int, rank: Int): Square {
            require(file in 0..7 && rank in 0..7) { "Fora do tabuleiro: $file,$rank" }
            return Square(rank * 8 + file)
        }

        fun parse(s: String): Square {
            require(s.length == 2 && s[0] in 'a'..'h' && s[1] in '1'..'8') { "Casa inválida: $s" }
            return of(s[0] - 'a', s[1] - '1')
        }
    }
}

/** Lance. Num "drop" (crazyhouse), [drop] é a peça colocada e from == to. */
data class Move(val from: Square, val to: Square, val promotion: PieceType? = null, val drop: PieceType? = null) {
    val uci: String get() = if (drop != null) "${drop.fenChar.uppercaseChar()}@${to.name}" else from.name + to.name + (promotion?.fenChar ?: "")

    override fun toString() = uci

    companion object {
        fun drop(type: PieceType, to: Square) = Move(to, to, drop = type)

        fun parseUci(s: String): Move {
            if (s.length == 4 && s[1] == '@') return drop(PieceType.fromChar(s[0]), Square.parse(s.substring(2, 4)))
            require(s.length == 4 || s.length == 5) { "Lance UCI inválido: $s" }
            return Move(
                Square.parse(s.substring(0, 2)),
                Square.parse(s.substring(2, 4)),
                if (s.length == 5) PieceType.fromChar(s[4]) else null,
            )
        }
    }
}
