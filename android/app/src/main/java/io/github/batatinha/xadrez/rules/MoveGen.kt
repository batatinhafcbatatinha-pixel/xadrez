package io.github.batatinha.xadrez.rules

private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
private val KING_STEPS = listOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
private val ROOK_DIRS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
private val BISHOP_DIRS = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private val PROMOTIONS = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)

private fun Square.offset(df: Int, dr: Int): Square? {
    val f = file + df
    val r = rank + dr
    return if (f in 0..7 && r in 0..7) Square.of(f, r) else null
}

fun Position.kingSquare(side: Side): Square =
    (0..63).map(::Square).first { pieceAt(it) == Piece(side, PieceType.KING) }

fun Position.isAttacked(sq: Square, by: Side): Boolean {
    // Peões: um peão de `by` ataca sq se estiver uma fileira "atrás" na diagonal.
    val pawnDr = if (by == Side.WHITE) -1 else 1
    for (df in listOf(-1, 1)) {
        val s = sq.offset(df, pawnDr) ?: continue
        if (pieceAt(s) == Piece(by, PieceType.PAWN)) return true
    }
    for ((df, dr) in KNIGHT_STEPS) {
        val s = sq.offset(df, dr) ?: continue
        if (pieceAt(s) == Piece(by, PieceType.KNIGHT)) return true
    }
    for ((df, dr) in KING_STEPS) {
        val s = sq.offset(df, dr) ?: continue
        if (pieceAt(s) == Piece(by, PieceType.KING)) return true
    }
    fun slides(dirs: List<Pair<Int, Int>>, types: Set<PieceType>): Boolean {
        for ((df, dr) in dirs) {
            var s = sq.offset(df, dr)
            while (s != null) {
                val p = pieceAt(s)
                if (p != null) {
                    if (p.side == by && p.type in types) return true
                    break
                }
                s = s.offset(df, dr)
            }
        }
        return false
    }
    return slides(ROOK_DIRS, setOf(PieceType.ROOK, PieceType.QUEEN)) ||
        slides(BISHOP_DIRS, setOf(PieceType.BISHOP, PieceType.QUEEN))
}

fun Position.isInCheck(): Boolean = isAttacked(kingSquare(sideToMove), sideToMove.other)

private fun Position.pseudoMoves(): List<Move> {
    val us = sideToMove
    val moves = ArrayList<Move>(48)
    for (i in 0..63) {
        val from = Square(i)
        val p = pieceAt(from) ?: continue
        if (p.side != us) continue
        when (p.type) {
            PieceType.PAWN -> {
                val dir = if (us == Side.WHITE) 1 else -1
                val startRank = if (us == Side.WHITE) 1 else 6
                val lastRank = if (us == Side.WHITE) 7 else 0
                fun add(to: Square) {
                    if (to.rank == lastRank) PROMOTIONS.forEach { moves += Move(from, to, it) } else moves += Move(from, to)
                }
                val one = from.offset(0, dir)
                if (one != null && pieceAt(one) == null) {
                    add(one)
                    val two = from.offset(0, 2 * dir)
                    if (from.rank == startRank && two != null && pieceAt(two) == null) moves += Move(from, two)
                }
                for (df in listOf(-1, 1)) {
                    val to = from.offset(df, dir) ?: continue
                    val target = pieceAt(to)
                    if ((target != null && target.side != us) || to == enPassant) add(to)
                }
            }
            PieceType.KNIGHT, PieceType.KING -> {
                for ((df, dr) in if (p.type == PieceType.KNIGHT) KNIGHT_STEPS else KING_STEPS) {
                    val to = from.offset(df, dr) ?: continue
                    val target = pieceAt(to)
                    if (target == null || target.side != us) moves += Move(from, to)
                }
            }
            else -> {
                val dirs = when (p.type) {
                    PieceType.ROOK -> ROOK_DIRS
                    PieceType.BISHOP -> BISHOP_DIRS
                    else -> ROOK_DIRS + BISHOP_DIRS
                }
                for ((df, dr) in dirs) {
                    var to = from.offset(df, dr)
                    while (to != null) {
                        val target = pieceAt(to)
                        if (target == null) moves += Move(from, to) else {
                            if (target.side != us) moves += Move(from, to)
                            break
                        }
                        to = to.offset(df, dr)
                    }
                }
            }
        }
    }
    // Roque
    val rank = if (us == Side.WHITE) 0 else 7
    val king = Square.of(4, rank)
    if (pieceAt(king) == Piece(us, PieceType.KING) && !isAttacked(king, us.other)) {
        val kChar = if (us == Side.WHITE) 'K' else 'k'
        val qChar = if (us == Side.WHITE) 'Q' else 'q'
        if (kChar in castling && pieceAt(Square.of(7, rank)) == Piece(us, PieceType.ROOK) &&
            pieceAt(Square.of(5, rank)) == null && pieceAt(Square.of(6, rank)) == null &&
            !isAttacked(Square.of(5, rank), us.other) && !isAttacked(Square.of(6, rank), us.other)
        ) moves += Move(king, Square.of(6, rank))
        if (qChar in castling && pieceAt(Square.of(0, rank)) == Piece(us, PieceType.ROOK) &&
            pieceAt(Square.of(1, rank)) == null && pieceAt(Square.of(2, rank)) == null && pieceAt(Square.of(3, rank)) == null &&
            !isAttacked(Square.of(3, rank), us.other) && !isAttacked(Square.of(2, rank), us.other)
        ) moves += Move(king, Square.of(2, rank))
    }
    return moves
}

fun Position.legalMoves(): List<Move> {
    val us = sideToMove
    return pseudoMoves().filter { m ->
        val next = play(m)
        !next.isAttacked(next.kingSquare(us), us.other)
    }
}

/** É roque? (rei andando duas colunas) */
fun Position.isCastleMove(m: Move): Boolean = isCastle(m)

internal fun Position.isCastle(m: Move): Boolean =
    pieceAt(m.from)?.type == PieceType.KING && kotlin.math.abs(m.to.file - m.from.file) == 2

/** É en passant? (peão indo na diagonal para casa vazia) */
internal fun Position.isEnPassant(m: Move): Boolean =
    pieceAt(m.from)?.type == PieceType.PAWN && m.from.file != m.to.file && pieceAt(m.to) == null

/** Aplica um lance (sem checar legalidade). */
fun Position.play(m: Move): Position {
    val b = boardCopy()
    val piece = b[m.from.index] ?: throw IllegalArgumentException("Sem peça em ${m.from}")
    val captured = b[m.to.index]
    val us = piece.side
    if (isEnPassant(m)) b[Square.of(m.to.file, m.from.rank).index] = null
    if (isCastle(m)) {
        val rank = m.from.rank
        val (rf, rt) = if (m.to.file == 6) 7 to 5 else 0 to 3
        b[Square.of(rt, rank).index] = b[Square.of(rf, rank).index]
        b[Square.of(rf, rank).index] = null
    }
    b[m.from.index] = null
    b[m.to.index] = if (m.promotion != null) Piece(us, m.promotion) else piece

    val newCastling = castling.toMutableSet()
    if (piece.type == PieceType.KING) {
        if (us == Side.WHITE) newCastling.removeAll(setOf('K', 'Q')) else newCastling.removeAll(setOf('k', 'q'))
    }
    for (sq in listOf(m.from, m.to)) when (sq.name) {
        "a1" -> newCastling.remove('Q'); "h1" -> newCastling.remove('K')
        "a8" -> newCastling.remove('q'); "h8" -> newCastling.remove('k')
    }
    val ep = if (piece.type == PieceType.PAWN && kotlin.math.abs(m.to.rank - m.from.rank) == 2)
        Square.of(m.from.file, (m.from.rank + m.to.rank) / 2) else null
    val half = if (piece.type == PieceType.PAWN || captured != null) 0 else halfmoveClock + 1
    val full = if (us == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber
    return Position(b, us.other, newCastling, ep, half, full)
}
