package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.localSan
import io.github.batatinha.xadrez.i18n.tr
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.rules.Variant
import io.github.batatinha.xadrez.rules.Variants
import io.github.batatinha.xadrez.rules.winner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Outcome
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.Side
import io.github.batatinha.xadrez.rules.castleInfo
import io.github.batatinha.xadrez.rules.isAttacked
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import io.github.batatinha.xadrez.rules.san
import kotlinx.coroutines.CancellationException
import kotlin.math.exp
import kotlin.math.roundToInt

/** Classificação de lance na análise pós-partida, com símbolo no estilo de revisão de xadrez. */
enum class ReviewQuality(private val pt: String, val symbol: String) {
    BRILLIANT("Brilhante", "!!"),
    GREAT("Ótimo", "!"),
    TRICKY("Lance astuto", "!?"),
    BEST("Melhor lance", "★"),
    EXCELLENT("Excelente", "✓"),
    GOOD("Bom lance", "✓"),
    FORCED("Lance forçado", "□"),
    INACCURACY("Imprecisão", "?!"),
    MISTAKE("Erro", "?"),
    BLUNDER("Vacilo", "??");

    val label: String get() = tr(pt)
}

data class ReviewedMove(
    val ply: Int,
    val side: Side,
    val move: Move,
    val san: String,
    val isPlayer: Boolean,
    val quality: ReviewQuality?,
    val lossCp: Int,
    val bestSan: String?,
    val comment: String,
    val fenBefore: String,
    val fenAfter: String,
    val alternative: Move? = null,
    val whiteBefore: Int? = null,
    val whiteAfter: Int? = null,
)

data class CoachReviewState(
    val loading: Boolean = true,
    val moves: List<ReviewedMove> = emptyList(),
    val total: Int = 0,
    val accuracy: Int? = null,
    val failure: String? = null,
)

data class ReviewResult(val moves: List<ReviewedMove>, val accuracy: Int?)

/** Uma sessão por partida. Reabrir a revisão reaproveita o progresso. */
internal class ReviewSession(
    private val scope: CoroutineScope,
    private val game: Game,
    private val player: Side,
    private val analyze: suspend (String, Int) -> List<EngineLine>,
) {
    constructor(scope: CoroutineScope, game: Game, player: Side, engine: ChessEngine) :
        this(scope, game, player, { fen, count ->
            engine.analyze(fen, count, depth = 10, movetimeMs = 450, variant = game.variant)
        })

    private val current = MutableStateFlow<CoachReviewState?>(null)
    val state = current.asStateFlow()

    fun start() {
        if (current.value != null) return
        val moves = game.history.map { it.move }
        current.value = CoachReviewState(total = moves.size)
        scope.launch {
            try {
                val result = CoachReviewer.analyze(
                    game.start.toFen(), moves, player, analyze, variant = game.variant,
                    onProgress = { items, total, accuracy ->
                        current.value = CoachReviewState(items.size < total, items, total, accuracy)
                    },
                )
                current.value = CoachReviewState(false, result.moves, moves.size, result.accuracy)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                current.value = current.value?.copy(loading = false, failure = tr("Não foi possível concluir a análise."))
            }
        }
    }
}

/** Analisa uma partida inteira lance a lance, com classificação e comentário em português. */
object CoachReviewer {
    const val MULTI_PV = 3
    /** Perda mínima de material (em peões) para considerar um sacrifício. */
    private const val SACRIFICE_LOSS_MATERIAL = 2
    private const val ONLY_MOVE_GAP_CP = 150

    suspend fun analyze(
        startFen: String,
        moves: List<Move>,
        playerSide: Side,
        analyze: suspend (String, Int) -> List<EngineLine>,
        variant: Variant = Variants.STANDARD,
        onProgress: (List<ReviewedMove>, Int, Int?) -> Unit = { _, _, _ -> },
    ): ReviewResult {
        if (moves.isEmpty()) return ReviewResult(emptyList(), null)
        val game = Game(Position.fromFen(startFen, variant))
        var fen = game.position.toFen()
        var beforeLines = safeAnalyze(analyze, fen, game.position)
        val reviewed = ArrayList<ReviewedMove>(moves.size)
        val playerLosses = ArrayList<Int>()
        for (i in moves.indices) {
            val before = game.position
            val lastCapture = game.history.lastOrNull()?.takeIf { it.captured != null }?.landing
            val played = game.play(moves[i])
            val nextFen = game.position.toFen()
            val afterLines = if (game.outcome == null) safeAnalyze(analyze, nextFen, game.position) else emptyList()
            val item = classifyMove(
                i, before, game.outcome, played.move, played.san.localSan(),
                beforeLines, afterLines, playerSide, fen, nextFen,
                recapture = played.captured != null && lastCapture == played.landing,
            )
            fen = nextFen
            reviewed += item
            if (item.isPlayer && item.quality != null && item.quality != ReviewQuality.FORCED) {
                playerLosses += item.lossCp
            }
            onProgress(reviewed.toList(), moves.size, accuracyPercent(playerLosses))
            beforeLines = afterLines
        }
        return ReviewResult(reviewed.toList(), accuracyPercent(playerLosses))
    }

    internal fun whiteScore(cp: Int?, side: Side): Int? =
        if (side == Side.WHITE) cp else cp?.let { -it }

    /** Snapshot anterior à suspensão. O tabuleiro real pode mudar durante a busca. */
    internal suspend fun live(
        game: Game,
        grades: Boolean,
        analyze: suspend (String, Int) -> List<EngineLine>,
    ): Pair<Int?, ReviewQuality?> {
        val position = game.position
        val before = game.previousPosition
        val last = game.history.lastOrNull()
        val ply = game.history.lastIndex
        val previous = game.history.getOrNull(ply - 1)
        val outcome = game.outcome?.takeUnless { it is Outcome.Resign || it is Outcome.Timeout }
        val fen = position.toFen()
        val replies = if (outcome == null) safeAnalyze(analyze, fen, position) else emptyList()
        if (!grades || before == null || last == null) {
            val cp = if (outcome == null) whiteScore(replies.firstOrNull()?.cp, position.sideToMove)
                else when (outcome.winner) { Side.WHITE -> 100_000; Side.BLACK -> -100_000; null -> 0 }
            return cp to null
        }
        val beforeFen = before.toFen()
        val item = classifyMove(
            ply, before, outcome, last.move, last.san.localSan(),
            safeAnalyze(analyze, beforeFen, before), replies, last.moved.side, beforeFen, fen,
            recapture = last.captured != null && previous?.captured != null && previous.landing == last.landing,
        )
        return item.whiteAfter to item.quality
    }

    private suspend fun safeAnalyze(
        analyze: suspend (String, Int) -> List<EngineLine>,
        fen: String,
        position: Position,
    ): List<EngineLine> = try {
        val legal = position.legalMoves().toSet()
        analyze(fen, MULTI_PV).filter { it.move in legal }.distinctBy { it.move }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Throwable) {
        emptyList()
    }

    private fun classifyMove(
        ply: Int,
        beforePos: Position,
        outcome: Outcome?,
        move: Move,
        playedSan: String,
        beforeLines: List<EngineLine>,
        afterLines: List<EngineLine>,
        playerSide: Side,
        fenBefore: String,
        fenAfter: String,
        recapture: Boolean,
    ): ReviewedMove {
        val mover = beforePos.sideToMove
        val before = beforeLines.firstOrNull()
        val bestSan = before?.move?.let { runCatching { beforePos.san(it).localSan() }.getOrNull() }
        val won = outcome?.winner == mover
        val lost = outcome?.winner == mover.other
        val variant = beforePos.variant
        val forced = beforePos.legalMoves().size == 1
        // Compare na mesma busca sempre que o lance estiver entre as linhas do MultiPV.
        val playedLine = beforeLines.firstOrNull { it.move == move }
        val score = when {
            won -> 100_000
            lost -> -100_000
            outcome != null -> 0
            playedLine != null -> playedLine.cp
            else -> afterLines.firstOrNull()?.cp?.let { -it }
        }
        val lossCp = if (won || forced || before == null || score == null || before.move == move) 0
            else CoachJudge.cpLoss(before.cp, score)
        val baseQuality = when {
            won -> ReviewQuality.BEST
            forced -> ReviewQuality.FORCED
            before == null || score == null -> null
            else -> classifyReview(before.move == move, lossCp, beforeLines, beforePos, move, mover, score)
        }
        val trick = if ((variant == Variants.STANDARD || variant == Variants.CHESS960) && before != null && outcome == null && !recapture &&
            (baseQuality == ReviewQuality.GOOD || baseQuality == ReviewQuality.INACCURACY)
        ) trickyThreat(beforePos, move, before.move, afterLines) else null
        val quality = if (trick != null) ReviewQuality.TRICKY else baseQuality
        val comment = when {
            trick != null -> tr("%s cria %s. Uma resposta imprecisa pode custar caro.", playedSan, trick.description)
            outcome is Outcome.VariantWin -> {
                val side = if (outcome.winner == Side.WHITE) tr("Brancas") else tr("Pretas")
                tr("%s encerra a partida. %s vencem pela regra da variante (%s).", playedSan, side, tr(outcome.reason))
            }
            outcome is Outcome.VariantDraw -> tr("Empate após %s (%s).", playedSan, tr(outcome.reason))
            outcome is Outcome.Checkmate -> tr("Xeque-mate! %s encerra a partida.", playedSan)
            outcome == Outcome.Stalemate -> tr("%s afoga o rei e empata a partida.", playedSan)
            outcome == Outcome.Threefold -> tr("%s empata por repetição de posição.", playedSan)
            outcome == Outcome.Insufficient -> tr("%s deixa material insuficiente para dar mate.", playedSan)
            outcome == Outcome.FiftyMoves -> tr("%s empata pela regra dos 50 lances.", playedSan)
            variant == Variants.STANDARD && quality != null && lossCp > 0 && (before?.mate ?: 0) > 0 && score != null && score <= 0 ->
                tr("%s deixa escapar um mate forçado. %s garantia o mate.", playedSan, bestSan)
            variant == Variants.STANDARD && quality != null && lossCp > 0 && (playedLine?.mate?.let { it < 0 }
                ?: ((afterLines.firstOrNull()?.mate ?: 0) > 0)) ->
                tr("%s permite mate forçado. O melhor era %s.", playedSan, bestSan)
            else -> reviewComment(quality, playedSan, bestSan)
        }
        return ReviewedMove(
            ply = ply,
            side = mover,
            move = move,
            san = playedSan,
            isPlayer = mover == playerSide,
            quality = quality,
            lossCp = lossCp,
            bestSan = bestSan,
            comment = comment,
            fenBefore = fenBefore,
            fenAfter = fenAfter,
            whiteBefore = whiteScore(before?.cp, mover),
            whiteAfter = if (outcome != null) whiteScore(score, mover)
                else whiteScore(afterLines.firstOrNull()?.cp, mover.other) ?: whiteScore(score, mover),
            alternative = before?.move?.takeIf { !won && it != move && bestSan != null },
        )
    }

    private enum class Threat(private val pt: String) {
        FORK("um ataque duplo"), MATE("uma ameaça de mate"), SACRIFICE("uma armadilha com sacrifício");

        val description: String get() = tr(pt)
    }

    // Sem dados de popularidade por rating, usamos a diferença entre as duas melhores defesas.
    private fun trickyThreat(pos: Position, move: Move, best: Move, replies: List<EngineLine>): Threat? {
        if ((onlyMoveGap(replies) ?: 0) < 100 || replies[0].move == replies[1].move) return null
        val forward = if (pos.sideToMove == Side.WHITE) 1 else -1
        if ((move.to.rank - move.from.rank) * forward < 0) return null
        val threats = threats(pos, move)
        if (threats.isEmpty()) return null
        return (threats - threats(pos, best)).firstOrNull()
    }

    private fun threats(pos: Position, move: Move): Set<Threat> = buildSet {
        val mover = pos.sideToMove
        val after = pos.play(move)
        // Hipótese tática: o que aconteceria se o adversário ignorasse a ameaça?
        val attack = Position(after.boardCopy(), mover, after.castling, null, 0, after.fullmoveNumber, after.variant)
        val moves = attack.legalMoves()
        val check = after.isInCheck()
        val targets = moves.filter { it.from == move.to && (after.pieceAt(it.to)?.type?.value ?: 0) >= 3 }
            .map { it.to }.distinct()
        if (targets.size >= 2 || (check && targets.isNotEmpty())) add(Threat.FORK)
        if (!check && moves.any {
                val next = attack.play(it)
                next.isInCheck() && next.legalMoves().isEmpty()
            }) add(Threat.MATE)
        if (losesMaterialBySacrifice(pos, move, mover)) add(Threat.SACRIFICE)
    }

    fun classifyReview(
        playedBest: Boolean,
        lossCp: Int,
        beforeLines: List<EngineLine>,
        beforePos: Position,
        played: Move,
        mover: Side,
        afterEvalForMover: Int,
    ): ReviewQuality {
        if (playedBest) {
            if (!beforePos.variant.antichess && !beforePos.variant.atomic && !beforePos.variant.drops &&
                afterEvalForMover >= 100 && losesMaterialBySacrifice(beforePos, played, mover)
            ) {
                return ReviewQuality.BRILLIANT
            }
            val gap = onlyMoveGap(beforeLines)
            if (gap != null && gap >= ONLY_MOVE_GAP_CP && beforeLines[1].cp < 200 && afterEvalForMover > -200) return ReviewQuality.GREAT
            return ReviewQuality.BEST
        }
        return when {
            lossCp <= 20 -> ReviewQuality.EXCELLENT
            lossCp < CoachJudge.INACCURACY_LOSS -> ReviewQuality.GOOD
            lossCp < CoachJudge.MISTAKE_LOSS -> ReviewQuality.INACCURACY
            lossCp < CoachJudge.BLUNDER_LOSS -> ReviewQuality.MISTAKE
            else -> ReviewQuality.BLUNDER
        }
    }

    /** Diferença entre a melhor linha e a segunda melhor; grande = lance quase único. */
    fun onlyMoveGap(beforeLines: List<EngineLine>): Int? {
        if (beforeLines.size < 2) return null
        val best = CoachJudge.clampEval(beforeLines[0].cp)
        val second = CoachJudge.clampEval(beforeLines[1].cp)
        return (best - second).coerceAtLeast(0)
    }

    /**
     * Detecta um sacrifício material: a peça movida (não peão/rei) pode ser capturada pelo
     * adversário e, mesmo com a melhor recaptura, o lado perde pelo menos dois pontos de material.
     */
    fun losesMaterialBySacrifice(beforePos: Position, played: Move, mover: Side): Boolean {
        if (played.drop != null || played.promotion != null) return false
        val moved = beforePos.pieceAt(played.from) ?: return false
        if (moved.type == PieceType.KING || moved.type == PieceType.PAWN) return false
        if (beforePos.castleInfo(played) != null) return false
        val after = beforePos.play(played)
        if (after.pieceAt(played.to)?.side != mover) return false
        if (!after.isAttacked(played.to, mover.other)) return false
        val captures = after.legalMoves().filter { it.to == played.to && it.from != played.to }
        if (captures.isEmpty()) return false
        val baseMat = materialFor(mover, beforePos)
        var maxLoss = 0
        for (capture in captures) {
            val afterCapture = after.play(capture)
            val recaptures = afterCapture.legalMoves().filter {
                it.to == played.to && afterCapture.pieceAt(it.from)?.side == mover
            }
            val materialAfter = if (recaptures.isEmpty()) {
                materialFor(mover, afterCapture)
            } else {
                recaptures.maxOf { rec -> materialFor(mover, afterCapture.play(rec)) }
            }
            val loss = baseMat - materialAfter
            if (loss > maxLoss) maxLoss = loss
        }
        return maxLoss >= SACRIFICE_LOSS_MATERIAL
    }

    private fun materialFor(side: Side, pos: Position): Int {
        var sum = 0
        for (sq in pos.squares) {
            val p = pos.pieceAt(sq) ?: continue
            sum += if (p.side == side) p.type.value else -p.type.value
        }
        return sum
    }

    fun accuracyPercent(losses: List<Int>): Int? {
        if (losses.isEmpty()) return null
        val avg = losses.map { 100.0 * exp(-it.coerceAtLeast(0) / 350.0) }.average()
        return avg.roundToInt().coerceIn(0, 100)
    }

    fun reviewComment(quality: ReviewQuality?, playedSan: String, bestSan: String?): String {
        if (quality == null) return tr("Sem análise do motor para este lance.")
        val best = bestSan ?: playedSan
        return when (quality) {
            ReviewQuality.FORCED -> tr("%s era o único lance legal.", playedSan)
            ReviewQuality.BRILLIANT ->
                tr("Lance brilhante! %s é um sacrifício que funciona.", playedSan)
            ReviewQuality.TRICKY -> tr("%s cria uma ameaça difícil de responder.", playedSan)
            ReviewQuality.GREAT ->
                tr("Ótimo lance! %s supera as outras opções analisadas.", playedSan)
            ReviewQuality.BEST ->
                tr("Melhor lance! %s é exatamente o que a posição pedia.", playedSan)
            ReviewQuality.EXCELLENT ->
                if (best == playedSan) tr("Excelente! %s resolve bem a posição.", playedSan)
                else tr("Excelente! %s é quase tão bom quanto %s.", playedSan, best)
            ReviewQuality.GOOD ->
                if (best == playedSan) tr("Bom lance. %s mantém a posição saudável.", playedSan)
                else tr("Bom lance. %s funciona. %s era um pouco mais preciso.", playedSan, best)
            ReviewQuality.INACCURACY ->
                if (best == playedSan) tr("Imprecisão: %s perde um pouco de precisão.", playedSan)
                else tr("Imprecisão: %s deixa passar %s.", playedSan, best)
            ReviewQuality.MISTAKE ->
                if (best == playedSan) tr("Erro: %s custa vantagem.", playedSan)
                else tr("Erro: %s custa vantagem. O melhor era %s.", playedSan, best)
            ReviewQuality.BLUNDER ->
                if (best == playedSan) tr("Vacilo! %s compromete a partida.", playedSan)
                else tr("Vacilo! %s compromete a partida. O melhor era %s.", playedSan, best)
        }
    }
}
