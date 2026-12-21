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

/** Força e estilo de quem joga; compartilhado entre bots e treinadores. */
data class BrainProfile(
    val depth: Int,
    val multiPv: Int,
    val randomChance: Float,
    val worstChance: Float,
    val toleranceCp: Int,
    val noiseCp: Int,
    val style: BotStyle = BotStyle(),
    /** Limite de tempo da busca; com profundidade alta, é o que define a força real. */
    val movetimeMs: Int? = null,
)

fun Bot.profile() = BrainProfile(depth, multiPv, randomChance, worstChance, toleranceCp, noiseCp, style)

/** Escolhe o lance do bot a partir das linhas do Stockfish e da personalidade. */
class BotBrain(private val engine: ChessEngine, private val rng: Random = Random.Default) {

    /** Avaliação (do ponto de vista de quem joga) da última análise; usada para detectar vacilos. */
    suspend fun decide(bot: Bot, pos: Position): Pair<BotDecision, List<EngineLine>> = decide(bot.profile(), pos)

    suspend fun decide(profile: BrainProfile, pos: Position): Pair<BotDecision, List<EngineLine>> {
        val legal = pos.legalMoves()
        val lines = engine.analyze(pos.toFen(), profile.multiPv, profile.depth, profile.movetimeMs, variant = pos.variant).filter { it.move in legal }
        val eval = lines.firstOrNull()?.cp
        if (lines.isEmpty()) return BotDecision(legal.random(rng), null) to lines
        if (rng.nextFloat() < profile.randomChance) return BotDecision(legal.random(rng), eval) to lines
        if (lines.size > 1 && rng.nextFloat() < profile.worstChance) return BotDecision(lines.last().move, eval) to lines
        val best = lines.first().cp
        // nunca larga um mate a favor
        if (lines.first().mate?.let { it > 0 } == true && profile.toleranceCp < 300) return BotDecision(lines.first().move, eval) to lines
        val candidates = lines.filter { best - it.cp <= profile.toleranceCp }
        val pick = candidates.maxBy { it.cp + styleBonus(profile.style, pos, it.move) + ((rng.nextFloat() * 2 - 1) * profile.noiseCp).toInt() }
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
