package io.github.batatinha.xadrez.rules

sealed interface Outcome {
    data class Checkmate(val winner: Side) : Outcome
    data object Stalemate : Outcome
    data object Threefold : Outcome
    data object FiftyMoves : Outcome
    data object Insufficient : Outcome
    data class Resign(val winner: Side) : Outcome
    data class Timeout(val winner: Side) : Outcome
    /** Vitória por regra de variante (três xeques, colina, explosão, antixadrez). */
    data class VariantWin(val winner: Side, val reason: String) : Outcome
    /** Empate por regra de variante (corrida de reis). */
    data class VariantDraw(val reason: String) : Outcome
}

/** Quem venceu (null = empate). */
val Outcome.winner: Side?
    get() = when (this) {
        is Outcome.Checkmate -> winner
        is Outcome.Resign -> winner
        is Outcome.Timeout -> winner
        is Outcome.VariantWin -> winner
        else -> null
    }

data class PlayedMove(
    val move: Move,
    val san: String,
    val moved: Piece,
    val captured: Piece?,
    val capturedSquare: Square?,
    val rookMove: Pair<Square, Square>?,
    val givesCheck: Boolean,
    /** Onde a peça movida termina (no roque 960 difere de move.to). */
    val landing: Square = move.to,
    /** Peças que explodiram (atômico), fora a capturada. A peça movida some também. */
    val exploded: List<Pair<Square, Piece>> = emptyList(),
    /** Atômico: a peça que capturou explode junto. */
    val moverExplodes: Boolean = false,
) {
    val isDrop: Boolean get() = move.drop != null
}

private val HILL = setOf("d4", "e4", "d5", "e5")

/** Partida: posição atual, histórico e resultado. */
class Game(val start: Position = Position.START) {
    private val positions = mutableListOf(start)
    private val played = mutableListOf<PlayedMove>()
    private var resigned: Outcome? = null

    val variant: Variant get() = start.variant
    val position: Position get() = positions.last()
    val previousPosition: Position? get() = positions.getOrNull(positions.lastIndex - 1)
    val history: List<PlayedMove> get() = played
    var outcome: Outcome? = null
        private set

    fun play(move: Move): PlayedMove {
        require(outcome == null) { "Partida terminada" }
        val pos = position
        require(move in pos.legalMoves()) { "Lance ilegal: $move" }
        val moved = if (move.drop != null) Piece(pos.sideToMove, move.drop) else pos.pieceAt(move.from)!!
        val castle = pos.castleInfo(move)
        val capturedSquare = when {
            move.drop != null || castle != null -> null
            pos.isEnPassant(move) -> Square.of(move.to.file, move.from.rank)
            pos.pieceAt(move.to) != null -> move.to
            else -> null
        }
        val exploded = pos.explosion(move).filter { it != capturedSquare }.map { it to pos.pieceAt(it)!! }
        val san = pos.san(move)
        val next = pos.play(move)
        val pm = PlayedMove(
            move, san, moved, capturedSquare?.let { pos.pieceAt(it) }, capturedSquare,
            castle?.let { it.rook to it.rookTo }, next.isInCheck(),
            landing = castle?.kingTo ?: move.to, exploded = exploded,
            moverExplodes = variant.atomic && capturedSquare != null,
        )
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

    /** Material das brancas menos o das pretas (no crazyhouse conta o bolso). */
    fun materialBalance(): Int {
        var sum = 0
        val pos = position
        for (sq in pos.squares) {
            val p = pos.pieceAt(sq) ?: continue
            sum += if (p.side == Side.WHITE) p.type.value else -p.type.value
        }
        for ((p, n) in pos.pockets) sum += n * if (p.side == Side.WHITE) p.type.value else -p.type.value
        return sum
    }

    fun toSaved(): String = (listOf(variant.id + "#" + start.toFen()) + played.map { it.move.uci }).joinToString("|")

    private fun computeOutcome(): Outcome? {
        resigned?.let { return it }
        val pos = position
        val v = variant
        val mover = pos.sideToMove.other
        if (played.isNotEmpty()) {
            if (v.atomic && pos.kingSquareOrNull(pos.sideToMove) == null) return Outcome.VariantWin(mover, "o rei explodiu")
            if (v.checksToWin > 0 && pos.checksBy(mover) >= v.checksToWin) return Outcome.VariantWin(mover, "três xeques")
            if (v.hill && pos.kingSquareOrNull(mover)?.name in HILL) return Outcome.VariantWin(mover, "rei na colina")
            if (v.horde && pos.squares.none { pos.pieceAt(it)?.side == Side.WHITE }) return Outcome.VariantWin(Side.BLACK, "a horda caiu")
            if (v.racingKings) raceOutcome(pos)?.let { return it }
        }
        if (v.antichess) {
            val none = pos.squares.none { pos.pieceAt(it)?.side == pos.sideToMove }
            if (none) return Outcome.VariantWin(pos.sideToMove, "perdeu todas as peças")
            if (pos.legalMoves().isEmpty()) return Outcome.VariantWin(pos.sideToMove, "ficou sem lances")
        } else if (pos.legalMoves().isEmpty()) {
            return if (pos.isInCheck()) Outcome.Checkmate(mover) else Outcome.Stalemate
        }
        if (!v.drops && !v.antichess && !v.atomic && !v.horde && !v.racingKings && v.checksToWin == 0 && !v.hill && insufficient(pos)) return Outcome.Insufficient
        if (pos.halfmoveClock >= 100) return Outcome.FiftyMoves
        val key = pos.repetitionKey()
        if (positions.count { it.repetitionKey() == key } >= 3) return Outcome.Threefold
        return null
    }

    /** Corrida de reis: quem chegou à última fileira, com a chance de empate das pretas. */
    private fun raceOutcome(pos: Position): Outcome? {
        val top = pos.variant.ranks - 1
        val white = pos.kingSquareOrNull(Side.WHITE)?.rank == top
        val black = pos.kingSquareOrNull(Side.BLACK)?.rank == top
        return when {
            white && black -> Outcome.VariantDraw("os dois reis chegaram")
            black -> Outcome.VariantWin(Side.BLACK, "rei chegou primeiro")
            white && pos.sideToMove == Side.BLACK -> {
                // as pretas ainda podem empatar chegando agora
                val k = pos.kingSquare(Side.BLACK)
                val canReach = pos.legalMoves().any { it.from == k && it.to.rank == top }
                if (canReach) null else Outcome.VariantWin(Side.WHITE, "rei chegou primeiro")
            }
            white -> Outcome.VariantWin(Side.WHITE, "rei chegou primeiro")
            else -> null
        }
    }

    private fun insufficient(pos: Position): Boolean {
        val others = pos.squares.mapNotNull { sq -> pos.pieceAt(sq)?.let { sq to it } }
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
        fun of(variant: Variant): Game = Game(variant.startPosition())

        fun fromSaved(s: String): Game {
            val parts = s.split('|')
            val head = parts[0]
            val (variant, fen) = if ('#' in head) Variants.byId(head.substringBefore('#')) to head.substringAfter('#') else Variants.STANDARD to head
            val g = Game(Position.fromFen(fen, variant))
            parts.drop(1).filter { it.isNotBlank() }.forEach { g.play(Move.parseUci(it)) }
            return g
        }
    }
}
