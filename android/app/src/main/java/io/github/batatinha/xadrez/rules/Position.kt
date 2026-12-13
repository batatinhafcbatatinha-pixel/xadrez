package io.github.batatinha.xadrez.rules

/** Posição imutável. */
class Position(
    private val board: Array<Piece?>,
    val sideToMove: Side,
    val castling: Set<Char>,
    val enPassant: Square?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
) {
    init {
        require(board.size == 64)
    }

    fun pieceAt(sq: Square): Piece? = board[sq.index]

    /** Cópia do tabuleiro para quem precisa montar uma nova posição. */
    internal fun boardCopy(): Array<Piece?> = board.copyOf()

    /** FEN sem relógios: identifica a posição para repetição. */
    fun repetitionKey(): String = toFen().split(' ').take(4).joinToString(" ")

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = board[rank * 8 + file]
                if (p == null) empty++ else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(p.fenChar)
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        val c = "KQkq".filter { it in castling }.ifEmpty { "-" }
        return "$sb ${if (sideToMove == Side.WHITE) 'w' else 'b'} $c ${enPassant?.name ?: "-"} $halfmoveClock $fullmoveNumber"
    }

    override fun toString() = toFen()

    companion object {
        fun fromFen(fen: String): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "FEN inválido: $fen" }
            val rows = parts[0].split('/')
            require(rows.size == 8) { "FEN inválido: $fen" }
            val board = arrayOfNulls<Piece>(64)
            rows.forEachIndexed { i, row ->
                val rank = 7 - i
                var file = 0
                for (ch in row) {
                    if (ch.isDigit()) file += ch - '0' else {
                        require(file < 8) { "FEN inválido: $fen" }
                        board[rank * 8 + file] = Piece.fromFenChar(ch)
                        file++
                    }
                }
                require(file == 8) { "FEN inválido: $fen" }
            }
            val side = when (parts[1]) {
                "w" -> Side.WHITE
                "b" -> Side.BLACK
                else -> throw IllegalArgumentException("FEN inválido: $fen")
            }
            val castling = if (parts[2] == "-") emptySet() else parts[2].toSet().also {
                require(it.all { c -> c in "KQkq" }) { "FEN inválido: $fen" }
            }
            val ep = if (parts[3] == "-") null else Square.parse(parts[3])
            val half = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val full = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return Position(board, side, castling, ep, half, full)
        }

        val START: Position = fromFen("rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
    }
}
