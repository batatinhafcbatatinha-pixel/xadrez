package io.github.batatinha.xadrez.bots

import io.github.batatinha.xadrez.engine.ChessEngine
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.isCastleMove
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import io.github.batatinha.xadrez.rules.play
import kotlin.random.Random

data class BotDecision(val move: Move, val evalCp: Int?)

/** Escolhe o lance do bot a partir das linhas do Stockfish e da personalidade. */
class BotBrain(private val engine: ChessEngine, private val rng: Random = Random.Default) {

    /** Avaliação (do ponto de vista de quem joga) da última análise; usada para detectar vacilos. */
    suspend fun decide(bot: Bot, pos: Position): Pair<BotDecision, List<EngineLine>> {
        val legal = pos.legalMoves()
        val lines = engine.analyze(pos.toFen(), bot.multiPv, bot.depth, variant = pos.variant).filter { it.move in legal }
        val eval = lines.firstOrNull()?.cp
        if (lines.isEmpty()) return BotDecision(legal.random(rng), null) to lines
        if (rng.nextFloat() < bot.randomChance) return BotDecision(legal.random(rng), eval) to lines
        if (lines.size > 1 && rng.nextFloat() < bot.worstChance) return BotDecision(lines.last().move, eval) to lines
        val best = lines.first().cp
        // nunca larga um mate a favor
        if (lines.first().mate?.let { it > 0 } == true && bot.toleranceCp < 300) return BotDecision(lines.first().move, eval) to lines
        val candidates = lines.filter { best - it.cp <= bot.toleranceCp }
        val pick = candidates.maxBy { it.cp + styleBonus(bot.style, pos, it.move) + ((rng.nextFloat() * 2 - 1) * bot.noiseCp).toInt() }
        return BotDecision(pick.move, eval) to lines
    }

    private fun styleBonus(s: BotStyle, pos: Position, m: Move): Int {
        val piece = pos.pieceAt(m.from) ?: return 0
        val capture = pos.pieceAt(m.to) != null
        val check = pos.play(m).isInCheck()
        var b = 0
        if (capture) b += s.aggression - s.defense / 2
        if (check) b += s.aggression / 2 + 10
        if (!capture && !check) b += s.defense / 3
        if (pos.isCastleMove(m)) b += s.defense
        when (piece.type) {
            PieceType.BISHOP -> b += s.bishopLove
            PieceType.PAWN -> b += s.pawnStorm
            PieceType.QUEEN -> b += s.queenLove
            else -> Unit
        }
        return b
    }
}
