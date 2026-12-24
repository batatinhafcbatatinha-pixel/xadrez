package io.github.batatinha.xadrez.bots

import kotlin.math.PI
import io.github.batatinha.xadrez.engine.EngineLine
import io.github.batatinha.xadrez.rules.Game
import io.github.batatinha.xadrez.rules.Move
import io.github.batatinha.xadrez.rules.Position
import io.github.batatinha.xadrez.rules.isInCheck
import io.github.batatinha.xadrez.rules.legalMoves
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Tempo de pensar "humano" em partidas com relógio, calibrado com partidas reais.
 *
 * Fonte: ~135 mil lances de partidas ranqueadas do banco aberto do Lichess (novembro de 2026), que
 * registra o relógio a cada lance. Medianas em segundos:
 *
 *     ritmo    lances 2-6   7-12   13-30   31-45   46+   recaptura   em xeque
 *     1 min        1          1      2       1      0        1           1
 *     3 min        1          2      4       2      1        1           2
 *     5 min        2          4      6       4      2        2           3
 *     10 min       2          6      8       5      3        2           3
 *
 * - A maioria dos lances sai rápido e uns poucos demoram muito: a distribuição é log-normal,
 *   com desvio perto de 0,9.
 * - O nível muda pouco o meio do jogo (7 s abaixo de 1000, 9 s acima de 1900, em 10 min); a
 *   diferença está na abertura, que o forte joga de memória.
 * - Em partidas de 15 minutos ou mais as pessoas chegam a gastar minutos num lance. Aí o app se
 *   afasta da realidade de propósito: esperar tanto por um bot não tem graça, então o ritmo para
 *   perto do de 10 minutos e nenhum lance passa de [MAX_MS].
 */
object HumanPace {
    fun thinkMs(
        pos: Position,
        lines: List<EngineLine>,
        chosen: Move,
        remainingMs: Long,
        time: Clock,
        plies: Int,
        elo: Int,
        recapture: Boolean = false,
        rng: Random = Random.Default,
    ): Long {
        if (remainingMs <= 0) return 0
        val safe = if (remainingMs < 20_000) remainingMs / 25 else remainingMs / 10
        val legal = pos.legalMoves().size
        if (legal <= 1) return rng.nextLong(500, 1_300).coerceAtMost(safe)

        val best = lines.firstOrNull()
        val second = lines.getOrNull(1)
        val gap = if (best != null && second != null) best.cp - second.cp else null
        // Recaptura, mate na mão ou só um lance que presta: ninguém gasta o relógio nisso.
        val obvious = recapture || (best?.mate ?: 0) > 0 || (gap != null && gap >= 300)
        val skill = ((elo - 600) / 1600.0).coerceIn(0.0, 1.0)
        val factor = when {
            obvious -> .25
            legal <= 3 || pos.isInCheck() -> .4
            else -> phase(plies / 2 + 1, skill) * doubt(lines, chosen, gap)
        }
        // Quem já gastou boa parte do relógio acelera.
        val pressure = (remainingMs / (time.initialMs * .35)).coerceIn(.25, 1.0)
        val median = middlegameMedianMs(time) * factor * pressure

        val top = min(if (obvious) OBVIOUS_MAX_MS else MAX_MS, safe)
        // Um teto fixo faria todos os lances longos durarem exatamente o mesmo.
        val cap = (top * (.75 + .25 * rng.nextDouble())).toLong()
        return (median * exp(SIGMA * gaussian(rng))).toLong().coerceIn(min(MIN_MS, cap), cap)
    }

    /** Mediana de um lance comum no meio do jogo, interpolada entre os ritmos medidos. */
    private fun middlegameMedianMs(time: Clock): Double {
        val s = (time.initialMs + 40 * time.incrementMs) / 1000.0
        if (s <= MEDIANS.first().first) return MEDIANS.first().second * 1000 * s / MEDIANS.first().first
        for ((a, b) in MEDIANS.zipWithNext()) {
            if (s <= b.first) return 1000 * lerp(a.second, b.second, (s - a.first) / (b.first - a.first))
        }
        return MEDIANS.last().second * 1000
    }

    private fun phase(moveNo: Int, skill: Double) = when {
        moveNo <= 6 -> lerp(.42, .22, skill)
        moveNo <= 12 -> lerp(.85, .6, skill)
        moveNo <= 30 -> lerp(.9, 1.1, skill)
        moveNo <= 45 -> .6
        else -> .38
    }

    /** Várias opções parecidas pedem mais tempo; uma que se destaca, menos. */
    private fun doubt(lines: List<EngineLine>, chosen: Move, gap: Int?): Double {
        val best = lines.firstOrNull() ?: return 1.0
        return when {
            gap == null -> 1.0
            lines.count { best.cp - it.cp <= 40 } == lines.size.coerceAtMost(3) && chosen == best.move -> 1.3
            gap >= 120 -> .7
            else -> 1.0
        }
    }

    private fun gaussian(rng: Random) =
        sqrt(-2 * ln(1 - rng.nextDouble())) * cos(2 * PI * rng.nextDouble())

    private fun lerp(a: Double, b: Double, t: Double) = a + (b - a) * t

    /** Tempo da partida (s) → mediana no meio do jogo (s). */
    private val MEDIANS = listOf(60.0 to 1.8, 180.0 to 4.0, 300.0 to 6.0, 600.0 to 8.0, 1800.0 to 9.0)
    private const val SIGMA = .9
    private const val MIN_MS = 500L
    private const val OBVIOUS_MAX_MS = 4_000L
    private const val MAX_MS = 20_000L

    data class Clock(val initialMs: Long, val incrementMs: Long)
}

/** [move] toma de volta a peça que acabou de capturar? */
fun Game.isRecapture(move: Move): Boolean =
    history.lastOrNull()?.let { it.captured != null && it.landing == move.to } == true
