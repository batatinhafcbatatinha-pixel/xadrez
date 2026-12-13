package io.github.batatinha.xadrez.rules

sealed interface Outcome {
    data class Checkmate(val winner: Side) : Outcome
    data object Stalemate : Outcome
    data object Threefold : Outcome
    data object FiftyMoves : Outcome
    data object Insufficient : Outcome
    data class Resign(val winner: Side) : Outcome
    data class Timeout(val winner: Side) : Outcome
}

data class PlayedMove(
    val move: Move,
    val san: String,
    val moved: Piece,
    val captured: Piece?,
    val capturedSquare: Square?,
    val rookMove: Pair<Square, Square>?,
    val givesCheck: Boolean,
)

/** Partida: posição atual, histórico e resultado. */
class Game(val start: Position = Position.START) {
    private val positions = mutableListOf(start)
    private val played = mutableListOf<PlayedMove>()
    private var resigned: Outcome? = null

    val position: Position get() = positions.last()
    val history: List<PlayedMove> get() = played
    var outcome: Outcome? = null
        private set

    fun play(move: Move): PlayedMove {
        require(outcome == null) { "Partida terminada" }
        val pos = position
        require(move in pos.legalMoves()) { "Lance ilegal: $move" }
        val moved = pos.pieceAt(move.from)!!
        val ep = pos.isEnPassant(move)
        val capturedSquare = when {
            ep -> Square.of(move.to.file, move.from.rank)
            pos.pieceAt(move.to) != null -> move.to
            else -> null
        }
        val rookMove = if (pos.isCastle(move)) {
            val r = move.from.rank
            if (move.to.file == 6) Square.of(7, r) to Square.of(5, r) else Square.of(0, r) to Square.of(3, r)
        } else null
        val san = pos.san(move)
        val next = pos.play(move)
        val pm = PlayedMove(move, san, moved, capturedSquare?.let { pos.pieceAt(it) }, capturedSquare, rookMove, next.isInCheck())
        positions += next
        played += pm
        outcome = computeOutcome()
        return pm
    }

    fun undo(): PlayedMove? {
        if (played.isEmpty()) return null
        positions.removeAt(positions.lastIndex)
        resigned = null
        outcome = null
        return played.removeAt(played.lastIndex).also { outcome = computeOutcome() }
    }

    fun resign(side: Side) {
        if (outcome != null) return
        resigned = Outcome.Resign(side.other)
        outcome = resigned
    }

    /** O relógio de [side] zerou. */
    fun timeout(side: Side) {
        if (outcome != null) return
        resigned = Outcome.Timeout(side.other)
        outcome = resigned
    }

    /** Material das brancas menos o das pretas. */
    fun materialBalance(): Int {
        var sum = 0
        for (i in 0..63) {
            val p = position.pieceAt(Square(i)) ?: continue
            sum += if (p.side == Side.WHITE) p.type.value else -p.type.value
        }
        return sum
    }

    fun toSaved(): String = (listOf(start.toFen()) + played.map { it.move.uci }).joinToString("|")

    private fun computeOutcome(): Outcome? {
        resigned?.let { return it }
        val pos = position
        if (pos.legalMoves().isEmpty()) {
            return if (pos.isInCheck()) Outcome.Checkmate(pos.sideToMove.other) else Outcome.Stalemate
        }
        if (insufficient(pos)) return Outcome.Insufficient
        if (pos.halfmoveClock >= 100) return Outcome.FiftyMoves
        val key = pos.repetitionKey()
        if (positions.count { it.repetitionKey() == key } >= 3) return Outcome.Threefold
        return null
    }

    private fun insufficient(pos: Position): Boolean {
        val others = (0..63).map(::Square).mapNotNull { sq -> pos.pieceAt(sq)?.let { sq to it } }
            .filter { it.second.type != PieceType.KING }
        if (others.isEmpty()) return true
        if (others.size == 1) return others[0].second.type in setOf(PieceType.BISHOP, PieceType.KNIGHT)
        // Só bispos, todos na mesma cor de casa
        if (others.all { it.second.type == PieceType.BISHOP }) {
            return others.map { (it.first.file + it.first.rank) % 2 }.toSet().size == 1
        }
        return false
    }

    companion object {
        fun fromSaved(s: String): Game {
            val parts = s.split('|')
            val g = Game(Position.fromFen(parts[0]))
            parts.drop(1).filter { it.isNotBlank() }.forEach { g.play(Move.parseUci(it)) }
            return g
        }
    }
}
