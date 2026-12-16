package io.github.batatinha.xadrez.rules

import kotlin.math.abs

private val KNIGHT_STEPS = listOf(1 to 2, 2 to 1, 2 to -1, 1 to -2, -1 to -2, -2 to -1, -2 to 1, -1 to 2)
private val KING_STEPS = listOf(1 to 0, 1 to 1, 0 to 1, -1 to 1, -1 to 0, -1 to -1, 0 to -1, 1 to -1)
private val ROOK_DIRS = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)
private val BISHOP_DIRS = listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)
private val QUEEN_DIRS = ROOK_DIRS + BISHOP_DIRS
private val PAWN_CAPTURE_FILES = intArrayOf(-1, 1)
private val DROPPABLE = listOf(PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN)

private fun Position.off(sq: Square, df: Int, dr: Int): Square? {
    val f = sq.file + df
    val r = sq.rank + dr
    return if (variant.inBounds(f, r)) Square.of(f, r) else null
}

/**
 * Like [off], but index-based: returns the square index, or -1 when off the board.
 * Used in the hot loops (move generation, attack detection) so no boxed `Square?` is created per step.
 */
private fun Position.offIndex(index: Int, df: Int, dr: Int): Int {
    val f = index % 8 + df
    val r = index / 8 + dr
    return if (variant.inBounds(f, r)) r * 8 + f else -1
}

private fun Position.hasPiece(index: Int, side: Side, type: PieceType): Boolean {
    val p = pieceAt(Square(index))
    return p != null && p.side == side && p.type == type
}

fun Position.kingSquareOrNull(side: Side): Square? {
    for (sq in squares) if (hasPiece(sq.index, side, PieceType.KING)) return sq
    return null
}

fun Position.kingSquare(side: Side): Square = kingSquareOrNull(side) ?: error("Sem rei ${side}")

/** Casas vizinhas (as 8 em volta) dentro do tabuleiro. */
fun Position.neighbors(sq: Square): List<Square> = KING_STEPS.mapNotNull { (df, dr) -> off(sq, df, dr) }

fun Position.isAttacked(sq: Square, by: Side): Boolean {
    val i = sq.index
    val pawnDr = if (by == Side.WHITE) -1 else 1
    for (df in PAWN_CAPTURE_FILES) {
        val s = offIndex(i, df, pawnDr)
        if (s >= 0 && hasPiece(s, by, PieceType.PAWN)) return true
    }
    for ((df, dr) in KNIGHT_STEPS) {
        val s = offIndex(i, df, dr)
        if (s >= 0 && hasPiece(s, by, PieceType.KNIGHT)) return true
    }
    // no atômico o rei não captura, então não ataca
    if (!variant.atomic) for ((df, dr) in KING_STEPS) {
        val s = offIndex(i, df, dr)
        if (s >= 0 && hasPiece(s, by, PieceType.KING)) return true
    }
    return slides(i, by, ROOK_DIRS, PieceType.ROOK) || slides(i, by, BISHOP_DIRS, PieceType.BISHOP)
}

/** Does a [slider] (or queen) of [by] reach square [i] sliding along [dirs]? */
private fun Position.slides(i: Int, by: Side, dirs: List<Pair<Int, Int>>, slider: PieceType): Boolean {
    for ((df, dr) in dirs) {
        var s = offIndex(i, df, dr)
        while (s >= 0) {
            val p = pieceAt(Square(s))
            if (p != null) {
                if (p.side == by && (p.type == slider || p.type == PieceType.QUEEN)) return true
                break
            }
            s = offIndex(s, df, dr)
        }
    }
    return false
}

/** O rei de [side] está em xeque? (Antixadrez não tem xeque; no atômico reis encostados não estão.) */
fun Position.isInCheck(side: Side = sideToMove): Boolean {
    if (variant.antichess) return false
    val k = kingSquareOrNull(side) ?: return false
    if (variant.atomic) {
        val other = kingSquareOrNull(side.other)
        if (other != null && abs(other.file - k.file) <= 1 && abs(other.rank - k.rank) <= 1) return false
    }
    return isAttacked(k, side.other)
}

/** Para o roque: rei e torre e onde cada um termina. */
data class CastleInfo(val king: Square, val rook: Square, val kingTo: Square, val rookTo: Square)

/** Se o lance é um roque, devolve os detalhes. No 960 o lance é "rei captura a própria torre". */
fun Position.castleInfo(m: Move): CastleInfo? {
    if (m.drop != null || variant.castling == CastlingMode.NONE) return null
    val king = pieceAt(m.from) ?: return null
    if (king.type != PieceType.KING) return null
    val rank = m.from.rank
    val rookSq: Square = when (variant.castling) {
        CastlingMode.CHESS960 -> m.to.takeIf { pieceAt(it) == Piece(king.side, PieceType.ROOK) } ?: return null
        else -> {
            if (m.to.rank != rank || abs(m.to.file - m.from.file) != 2) return null
            val kingside = m.to.file > m.from.file
            castling.firstOrNull { it.rank == rank && (it.file > m.from.file) == kingside && pieceAt(it) == Piece(king.side, PieceType.ROOK) }
                ?: return null
        }
    }
    val kingside = rookSq.file > m.from.file
    return CastleInfo(m.from, rookSq, Square.of(if (kingside) 6 else 2, rank), Square.of(if (kingside) 5 else 3, rank))
}

private fun Position.castleMoves(us: Side): List<Move> {
    if (variant.castling == CastlingMode.NONE) return emptyList()
    val k = kingSquareOrNull(us) ?: return emptyList()
    val rank = if (us == Side.WHITE) 0 else variant.ranks - 1
    if (k.rank != rank || isInCheck(us)) return emptyList()
    val out = ArrayList<Move>(2)
    for (r in castling) {
        if (r.rank != rank || pieceAt(r) != Piece(us, PieceType.ROOK)) continue
        val kingside = r.file > k.file
        val kTo = Square.of(if (kingside) 6 else 2, rank)
        val rTo = Square.of(if (kingside) 5 else 3, rank)
        // todas as casas entre rei/torre e seus destinos devem estar livres (fora os dois)
        val span = listOf(k.file, r.file, kTo.file, rTo.file)
        val free = (span.min()..span.max()).all { f ->
            val s = Square.of(f, rank)
            s == k || s == r || pieceAt(s) == null
        }
        if (!free) continue
        // o rei não pode passar por casa atacada
        val step = if (kTo.file >= k.file) 1 else -1
        var safe = true
        var f = k.file
        while (true) {
            val s = Square.of(f, rank)
            if (s != k && isAttacked(s, us.other)) { safe = false; break }
            if (f == kTo.file) break
            f += step
        }
        if (!safe) continue
        out += if (variant.castling == CastlingMode.CHESS960) Move(k, r) else Move(k, kTo)
    }
    return out
}

private fun Position.pseudoMoves(): List<Move> {
    val us = sideToMove
    val moves = ArrayList<Move>(48)
    val lastRank = if (us == Side.WHITE) variant.ranks - 1 else 0
    for (from in squares) {
        val p = pieceAt(from) ?: continue
        if (p.side != us) continue
        when (p.type) {
            PieceType.PAWN -> {
                val dir = if (us == Side.WHITE) 1 else -1
                val startRank = if (us == Side.WHITE) 1 else variant.ranks - 2
                val canDouble = from.rank == startRank || (variant.horde && us == Side.WHITE && from.rank == 0)
                fun add(to: Square) {
                    if (to.rank == lastRank) variant.promotions.forEach { moves += Move(from, to, it) } else moves += Move(from, to)
                }
                val one = off(from, 0, dir)
                if (one != null && pieceAt(one) == null) {
                    add(one)
                    val two = off(from, 0, 2 * dir)
                    if (variant.doubleStep && canDouble && two != null && pieceAt(two) == null) moves += Move(from, two)
                }
                for (df in PAWN_CAPTURE_FILES) {
                    val i = offIndex(from.index, df, dir)
                    if (i < 0) continue
                    val to = Square(i)
                    val target = pieceAt(to)
                    if ((target != null && target.side != us) || to == enPassant) add(to)
                }
            }
            PieceType.KNIGHT, PieceType.KING -> {
                for ((df, dr) in if (p.type == PieceType.KNIGHT) KNIGHT_STEPS else KING_STEPS) {
                    val i = offIndex(from.index, df, dr)
                    if (i < 0) continue
                    val to = Square(i)
                    val target = pieceAt(to)
                    // no atômico o rei não captura
                    if (target == null || (target.side != us && !(variant.atomic && p.type == PieceType.KING))) moves += Move(from, to)
                }
            }
            else -> {
                val dirs = when (p.type) {
                    PieceType.ROOK -> ROOK_DIRS
                    PieceType.BISHOP -> BISHOP_DIRS
                    else -> QUEEN_DIRS
                }
                for ((df, dr) in dirs) {
                    var i = offIndex(from.index, df, dr)
                    while (i >= 0) {
                        val to = Square(i)
                        val target = pieceAt(to)
                        if (target == null) moves += Move(from, to) else {
                            if (target.side != us) moves += Move(from, to)
                            break
                        }
                        i = offIndex(i, df, dr)
                    }
                }
            }
        }
    }
    moves += castleMoves(us)
    if (variant.drops) {
        for (t in DROPPABLE) {
            if (pocket(us, t) == 0) continue
            for (sq in squares) {
                if (pieceAt(sq) != null) continue
                if (t == PieceType.PAWN && (sq.rank == 0 || sq.rank == variant.ranks - 1)) continue
                moves += Move.drop(t, sq)
            }
        }
    }
    return moves
}

/** É captura? (inclui en passant; roque 960 não é) */
fun Position.isCapture(m: Move): Boolean {
    if (m.drop != null || castleInfo(m) != null) return false
    return pieceAt(m.to) != null || isEnPassant(m)
}

fun Position.legalMoves(): List<Move> {
    val us = sideToMove
    val pseudo = pseudoMoves()
    if (variant.antichess) {
        val captures = pseudo.filter { isCapture(it) }
        return captures.ifEmpty { pseudo }
    }
    return pseudo.filter { m ->
        val next = play(m)
        val mine = next.kingSquareOrNull(us)
        when {
            variant.horde && us == Side.WHITE -> true
            variant.racingKings -> !next.isInCheck(us) && !next.isInCheck(us.other)
            mine == null -> false
            variant.atomic && next.kingSquareOrNull(us.other) == null -> true
            else -> !next.isInCheck(us)
        }
    }
}

/** É roque? */
fun Position.isCastleMove(m: Move): Boolean = castleInfo(m) != null

internal fun Position.isCastle(m: Move): Boolean = castleInfo(m) != null

/** É en passant? (peão indo na diagonal para casa vazia) */
internal fun Position.isEnPassant(m: Move): Boolean =
    m.drop == null && pieceAt(m.from)?.type == PieceType.PAWN && m.from.file != m.to.file && pieceAt(m.to) == null

/** Casas que explodem numa captura atômica (além do capturador). */
fun Position.explosion(m: Move): List<Square> {
    if (!variant.atomic || !isCapture(m)) return emptyList()
    val victim = if (isEnPassant(m)) Square.of(m.to.file, m.from.rank) else m.to
    return (listOf(victim) + neighbors(m.to).filter { s -> pieceAt(s)?.let { it.type != PieceType.PAWN } == true && s != m.from })
        .distinct()
}

/** Aplica um lance (sem checar legalidade). */
fun Position.play(m: Move): Position {
    val b = boardCopy()
    val us = sideToMove
    // Pockets and promoted pieces only exist in crazyhouse: elsewhere the (empty) collections are
    // shared instead of being copied on every move.
    val newPockets = if (variant.drops || m.drop != null) HashMap(pockets) else null
    val newPromoted = if (variant.drops || promoted.isNotEmpty()) HashSet(promoted) else null

    if (m.drop != null) {
        b[m.to.index] = Piece(us, m.drop)
        val key = Piece(us, m.drop)
        newPockets!![key] = (newPockets[key] ?: 1) - 1
        val half = if (m.drop == PieceType.PAWN) 0 else halfmoveClock + 1
        val full = if (us == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber
        return finish(b, castling, null, half, full, newPockets, newPromoted ?: promoted)
    }

    val piece = b[m.from.index] ?: throw IllegalArgumentException("Sem peça em ${m.from}")
    val castle = castleInfo(m)
    val ep = isEnPassant(m)
    val capturedSq = when {
        castle != null -> null
        ep -> Square.of(m.to.file, m.from.rank)
        b[m.to.index] != null -> m.to
        else -> null
    }
    val captured = capturedSq?.let { b[it.index] }

    if (castle != null) {
        b[castle.king.index] = null
        b[castle.rook.index] = null
        b[castle.kingTo.index] = piece
        b[castle.rookTo.index] = Piece(us, PieceType.ROOK)
    } else {
        if (variant.drops && captured != null) {
            val type = if (capturedSq in newPromoted!!) PieceType.PAWN else captured.type
            val key = Piece(us, type)
            newPockets!![key] = (newPockets[key] ?: 0) + 1
        }
        if (capturedSq != null) { b[capturedSq.index] = null; newPromoted?.remove(capturedSq) }
        b[m.from.index] = null
        b[m.to.index] = if (m.promotion != null) Piece(us, m.promotion) else piece
        if (newPromoted != null && (newPromoted.remove(m.from) || (m.promotion != null && variant.drops))) newPromoted += m.to
        if (variant.atomic && captured != null) {
            for (s in explosion(m)) b[s.index] = null
            b[m.to.index] = null
        }
    }

    val newCastling = if (castling.isEmpty()) castling else castling.filterTo(LinkedHashSet()) { r ->
        // king moved => both rights lost; rook moved away (or was captured) => that right lost
        val p = b[r.index]
        !(piece.type == PieceType.KING && r.rank == m.from.rank) &&
            p != null && p.type == PieceType.ROOK && p.side == (if (r.rank == 0) Side.WHITE else Side.BLACK)
    }.also { kept ->
        // rei sumiu (atômico) => sem roque daquele lado
        for (side in Side.entries) {
            val rank = if (side == Side.WHITE) 0 else variant.ranks - 1
            if (kept.none { it.rank == rank }) continue
            if (squares.none { b[it.index]?.let { p -> p.side == side && p.type == PieceType.KING } == true }) kept.removeAll { it.rank == rank }
        }
    }
    val epSq = if (piece.type == PieceType.PAWN && abs(m.to.rank - m.from.rank) == 2)
        Square.of(m.from.file, (m.from.rank + m.to.rank) / 2) else null
    val half = if (piece.type == PieceType.PAWN || captured != null) 0 else halfmoveClock + 1
    val full = if (us == Side.BLACK) fullmoveNumber + 1 else fullmoveNumber
    return finish(b, newCastling, epSq, half, full, newPockets ?: pockets, newPromoted ?: promoted)
}

private fun Position.finish(
    b: Array<Piece?>, castling: Set<Square>, ep: Square?, half: Int, full: Int,
    pockets: Map<Piece, Int>, promoted: Set<Square>,
): Position {
    val us = sideToMove
    val next = Position(b, us.other, castling, ep, half, full, variant, checksGiven, if (pockets.isEmpty()) pockets else pockets.filterValues { it > 0 }, promoted)
    if (variant.checksToWin > 0 && next.isInCheck(us.other)) {
        val c = if (us == Side.WHITE) checksGiven.copy(first = checksGiven.first + 1) else checksGiven.copy(second = checksGiven.second + 1)
        return Position(b, us.other, castling, ep, half, full, variant, c, next.pockets, promoted)
    }
    return next
}
