package io.github.batatinha.xadrez.coach

import io.github.batatinha.xadrez.i18n.localSan
import io.github.batatinha.xadrez.i18n.tr
import io.github.batatinha.xadrez.bots.Mood
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.PieceType
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.castleInfo
import io.github.batatinha.xadrez.rules.isCapture
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.play
import io.github.batatinha.xadrez.rules.san
import kotlin.random.Random

enum class MoveQuality(private val pt: String) {
    BEST("Melhor lance!"),
    GOOD("Bom lance"),
    INACCURACY("Imprecisão"),
    MISTAKE("Erro"),
    BLUNDER("Vacilo!");

    val label: String get() = tr(pt)
}

/** O que o treinador achou do último lance do jogador. */
data class CoachFeedback(
    val quality: MoveQuality?,
    /** Quanto de avaliação (em centipeões) o lance custou. */
    val lossCp: Int,
    val playedSan: String,
    val bestSan: String?,
    val bestMove: Move?,
)

/** Classifica lances comparando a avaliação antes e depois, sempre pelo ponto de vista de quem jogou. */
object CoachJudge {
    /** Teto de avaliação para que posições ganhas/perdidas não distorçam a perda em centipeões. */
    const val EVAL_CAP = 1500
    const val INACCURACY_LOSS = 50
    const val MISTAKE_LOSS = 100
    const val BLUNDER_LOSS = 250

    fun clampEval(cp: Int): Int = cp.coerceIn(-EVAL_CAP, EVAL_CAP)

    /** Perda de avaliação do jogador: avaliação antes menos avaliação depois (nunca negativa). */
    fun cpLoss(beforePlayerCp: Int, afterPlayerCp: Int): Int =
        (clampEval(beforePlayerCp) - clampEval(afterPlayerCp)).coerceAtLeast(0)

    fun classify(lossCp: Int, playedBest: Boolean): MoveQuality = when {
        playedBest || lossCp <= 20 -> MoveQuality.BEST
        lossCp < INACCURACY_LOSS -> MoveQuality.GOOD
        lossCp < MISTAKE_LOSS -> MoveQuality.INACCURACY
        lossCp < BLUNDER_LOSS -> MoveQuality.MISTAKE
        else -> MoveQuality.BLUNDER
    }

    /**
     * [beforePos] é a posição antes do lance do jogador; [beforeLines] e [afterLines] são análises
     * do motor (a de depois é do ponto de vista do adversário, por isso é invertida).
     */
    fun evaluate(beforePos: Position, beforeLines: List<EngineLine>, afterLines: List<EngineLine>, played: Move): CoachFeedback {
        val playedSan = runCatching { beforePos.san(played).localSan() }.getOrDefault(played.uci)
        val before = beforeLines.firstOrNull()
        val after = afterLines.firstOrNull()
        if (before == null || after == null) return CoachFeedback(null, 0, playedSan, null, null)
        val loss = cpLoss(before.cp, -after.cp)
        val quality = classify(loss, playedBest = before.move == played)
        val bestSan = runCatching { beforePos.san(before.move).localSan() }.getOrNull()
        return CoachFeedback(quality, loss, playedSan, bestSan, before.move)
    }
}

/** Nome da peça com artigo definido, para encaixar nas frases sem contratar preposição errada. */
fun pieceLabel(type: PieceType): String = when (type) {
    PieceType.PAWN -> tr("o peão")
    PieceType.KNIGHT -> tr("o cavalo")
    PieceType.BISHOP -> tr("o bispo")
    PieceType.ROOK -> tr("a torre")
    PieceType.QUEEN -> tr("a dama")
    PieceType.KING -> tr("o rei")
}

/** Escolhe e preenche falas do treinador, usando cada frase uma vez antes de repetir. */
class CoachCommentary(private val coach: Coach, private val rng: Random = Random.Default) {
    private val remaining = mutableMapOf<CoachEvent, MutableList<String>>()
    private val lastByEvent = mutableMapOf<CoachEvent, String>()

    fun line(event: CoachEvent, vars: Map<String, String> = emptyMap()): String {
        val pool = remaining.getOrPut(event) { mutableListOf() }
        if (pool.isEmpty()) {
            pool.addAll(coach.lines.getValue(event).distinct())
            pool.shuffle(rng)
            if (pool.size > 1 && pool.last() == lastByEvent[event]) {
                pool.add(0, pool.removeAt(pool.lastIndex))
            }
        }
        val raw = pool.removeAt(pool.lastIndex)
        lastByEvent[event] = raw
        return fill(raw, vars)
    }

    fun fill(template: String, vars: Map<String, String>): String {
        var text = template
        for ((key, value) in vars) text = text.replace("{$key}", value)
        return text
    }

    companion object {
        /** Segunda pista: reforça o conceito do lance sem revelar a casa de destino nem a notação. */
        fun hintExtra(pos: Position, move: Move): String? {
            val next = runCatching { pos.play(move) }.getOrNull() ?: return null
            return when {
                pos.castleInfo(move) != null -> tr("Proteger o rei agora é prioridade.")
                move.promotion != null -> tr("Esse peão está a um passo da última fileira.")
                next.isInCheck() -> tr("Um lance com xeque ganharia tempo.")
                pos.isCapture(move) -> tr("Existe uma captura importante disponível.")
                else -> tr("Procure um lance que melhore essa peça e controle o centro.")
            }
        }

        /** Dica extra conforme o tipo de lance sugerido. */
        fun hintDetail(pos: Position, move: Move): String? {
            val next = runCatching { pos.play(move) }.getOrNull() ?: return null
            return when {
                pos.castleInfo(move) != null -> tr("Como está a segurança do seu rei?")
                move.promotion != null -> tr("Um peão está a um passo de virar dama.")
                next.isInCheck() -> tr("Esse lance ainda dá xeque e ganha tempo.")
                pos.isCapture(move) -> tr("Tem uma captura promissora no caminho.")
                else -> null
            }
        }
    }
}

/** Humor do treinador para cada evento. */
fun moodFor(event: CoachEvent): Mood = when (event) {
    CoachEvent.START, CoachEvent.PRAISE_BEST, CoachEvent.PRAISE_GOOD, CoachEvent.WIN -> Mood.HAPPY
    CoachEvent.INACCURACY, CoachEvent.HINT_PIECE, CoachEvent.HINT_MOVE -> Mood.THINKING
    CoachEvent.MISTAKE, CoachEvent.LOSE -> Mood.SAD
    CoachEvent.BLUNDER, CoachEvent.CHECK_WARNING -> Mood.SHOCKED
    CoachEvent.DRAW -> Mood.NEUTRAL
}
