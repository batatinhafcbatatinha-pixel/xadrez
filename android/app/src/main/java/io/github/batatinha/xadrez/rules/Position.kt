package io.github.batatinha.xadrez.rules

/**
 * Posição imutável. O tabuleiro é sempre 8x8 por dentro; variantes menores usam só o canto
 * (files x ranks) e as casas de fora ficam vazias e inalcançáveis.
 */
class Position(
    private val board: Array<Piece?>,
    val sideToMove: Side,
    /** Direitos de roque: casas das torres que ainda podem rocar. */
    val castling: Set<Square>,
    val enPassant: Square?,
    val halfmoveClock: Int,
    val fullmoveNumber: Int,
    val variant: Variant = Variants.STANDARD,
    /** Xeques dados por brancas e por pretas (três xeques). */
    val checksGiven: Pair<Int, Int> = 0 to 0,
    /** Bolso do crazyhouse: quantas peças de cada tipo cada lado tem. */
    val pockets: Map<Piece, Int> = emptyMap(),
    /** Casas com peças que nasceram de promoção (voltam como peão ao serem capturadas). */
    val promoted: Set<Square> = emptySet(),
) {
    init {
        require(board.size == 64)
    }

    fun pieceAt(sq: Square): Piece? = board[sq.index]

    fun pocket(side: Side, type: PieceType): Int = pockets[Piece(side, type)] ?: 0

    fun checksBy(side: Side) = if (side == Side.WHITE) checksGiven.first else checksGiven.second

    /** Casas do tabuleiro desta variante. */
    val squares: List<Square> get() = variant.squares

    /** Cópia do tabuleiro para quem precisa montar uma nova posição. */
    internal fun boardCopy(): Array<Piece?> = board.copyOf()

    // Positions are immutable, so the key is computed once (Game compares the whole history on every move).
    private var repKey: String? = null

    /** FEN sem relógios: identifica a posição para repetição. */
    fun repetitionKey(): String = repKey ?: toFen().split(' ').dropLast(2).joinToString(" ").also { repKey = it }

    fun toFen(): String {
        val sb = StringBuilder()
        for (rank in variant.ranks - 1 downTo 0) {
            var empty = 0
            for (file in 0 until variant.files) {
                val sq = Square.of(file, rank)
                val p = board[sq.index]
                if (p == null) empty++ else {
                    if (empty > 0) { sb.append(empty); empty = 0 }
                    sb.append(p.fenChar)
                    if (variant.drops && sq in promoted) sb.append('~')
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        if (variant.drops) {
            sb.append('[')
            for (side in Side.entries) for (t in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)) {
                repeat(pocket(side, t)) { sb.append(Piece(side, t).fenChar) }
            }
            sb.append(']')
        }
        val parts = mutableListOf(sb.toString(), if (sideToMove == Side.WHITE) "w" else "b", castlingFen(), enPassant?.name ?: "-")
        if (variant.checksToWin > 0) {
            parts += "${variant.checksToWin - checksGiven.first}+${variant.checksToWin - checksGiven.second}"
        }
        parts += "$halfmoveClock"
        parts += "$fullmoveNumber"
        return parts.joinToString(" ")
    }

    private fun castlingFen(): String {
        if (castling.isEmpty()) return "-"
        val sb = StringBuilder()
        for (side in Side.entries) {
            val rank = if (side == Side.WHITE) 0 else variant.ranks - 1
            val rooks = castling.filter { it.rank == rank }.sortedByDescending { it.file }
            for (r in rooks) {
                val c = if (variant.castling == CastlingMode.CHESS960) 'A' + r.file else if (r.file == 7) 'K' else 'Q'
                sb.append(if (side == Side.WHITE) c else c.lowercaseChar())
            }
        }
        return sb.toString()
    }

    override fun toString() = toFen()

    companion object {
        fun boardSquares(v: Variant): List<Square> = v.squares

        fun fromFen(fen: String, variant: Variant = Variants.STANDARD): Position {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "FEN inválido: $fen" }
            var placement = parts[0]
            val pockets = HashMap<Piece, Int>()
            // bolso: "...[Qn]" ou nona fileira "/Qn"
            val bracket = placement.indexOf('[')
            var pocketText = ""
            if (bracket >= 0) {
                pocketText = placement.substring(bracket + 1, placement.indexOf(']', bracket))
                placement = placement.substring(0, bracket)
            } else if (variant.drops && placement.count { it == '/' } == variant.ranks) {
                pocketText = placement.substringAfterLast('/')
                placement = placement.substringBeforeLast('/')
            }
            for (c in pocketText) { val p = Piece.fromFenChar(c); pockets[p] = (pockets[p] ?: 0) + 1 }

            val rows = placement.split('/')
            require(rows.size == variant.ranks) { "FEN inválido: $fen" }
            val board = arrayOfNulls<Piece>(64)
            val promoted = HashSet<Square>()
            rows.forEachIndexed { i, row ->
                val rank = variant.ranks - 1 - i
                var file = 0
                var j = 0
                while (j < row.length) {
                    val ch = row[j]
                    if (ch.isDigit()) {
                        var n = ch - '0'
                        if (j + 1 < row.length && row[j + 1].isDigit()) { n = n * 10 + (row[j + 1] - '0'); j++ }
                        file += n
                    } else if (ch == '~') {
                        promoted += Square.of(file - 1, rank)
                    } else {
                        require(file < variant.files) { "FEN inválido: $fen" }
                        board[Square.of(file, rank).index] = Piece.fromFenChar(ch)
                        file++
                    }
                    j++
                }
                require(file == variant.files) { "FEN inválido: $fen" }
            }
            val side = when (parts[1]) {
                "w" -> Side.WHITE
                "b" -> Side.BLACK
                else -> throw IllegalArgumentException("FEN inválido: $fen")
            }
            val castling = parseCastling(parts[2], board, variant)
            val ep = if (parts[3] == "-") null else Square.parse(parts[3])
            var rest = parts.drop(4)
            var checks = 0 to 0
            if (rest.isNotEmpty() && rest[0].contains('+') && !rest[0].startsWith("+")) {
                // formato Fairy: xeques restantes "3+3"
                val (w, b) = rest[0].split('+').map { it.toInt() }
                checks = (variant.checksToWin - w) to (variant.checksToWin - b)
                rest = rest.drop(1)
            }
            val half = rest.getOrNull(0)?.toIntOrNull() ?: 0
            val full = rest.getOrNull(1)?.toIntOrNull() ?: 1
            rest.getOrNull(2)?.takeIf { it.startsWith("+") }?.let { s ->
                // formato lichess: xeques dados "+1+0"
                val n = s.split('+').filter { it.isNotEmpty() }.map { it.toInt() }
                checks = n[0] to n[1]
            }
            return Position(board, side, castling, ep, half, full, variant, checks, pockets, promoted)
        }

        private fun parseCastling(s: String, board: Array<Piece?>, v: Variant): Set<Square> {
            if (s == "-" || v.castling == CastlingMode.NONE) return emptySet()
            val out = HashSet<Square>()
            for (c in s) {
                val side = if (c.isUpperCase()) Side.WHITE else Side.BLACK
                val rank = if (side == Side.WHITE) 0 else v.ranks - 1
                val rook = Piece(side, PieceType.ROOK)
                val kingFile = (0 until v.files).firstOrNull { board[Square.of(it, rank).index] == Piece(side, PieceType.KING) } ?: continue
                val file: Int? = when (c.uppercaseChar()) {
                    'K' -> (v.files - 1 downTo kingFile + 1).firstOrNull { board[Square.of(it, rank).index] == rook }
                    'Q' -> (0 until kingFile).firstOrNull { board[Square.of(it, rank).index] == rook }
                    in 'A'..'H' -> (c.uppercaseChar() - 'A').takeIf { board[Square.of(it, rank).index] == rook }
                    else -> null
                }
                if (file != null) out += Square.of(file, rank)
            }
            return out
        }

        val START: Position = fromFen(STANDARD_FEN)
    }
}
